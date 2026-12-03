package org.denisborovkov.librarymanager2.service;

import org.denisborovkov.librarymanager2.dto.user.*;
import org.denisborovkov.librarymanager2.enums.UserStatus;
import org.denisborovkov.librarymanager2.exception.UserNotFoundException;
import org.denisborovkov.librarymanager2.mappers.UserMapperImpl;
import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {
    @Mock UserRepository users;
    @Mock PasswordEncoder passwordEncoder;
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, new UserMapperImpl(), passwordEncoder);
    }

    @Test
    void newUsersAreActiveAndExposeGeneratedIdentity() {
        when(passwordEncoder.encode("password")).thenReturn("encodedPassword");
        when(users.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            assertThat(user.getUserStatus()).isEqualTo(UserStatus.ACTIVE);
            assertThat(user.getPassword()).isEqualTo("encodedPassword");
            user.setId(12L);
            return user;
        });
        assertThat(service.createUser(new CreateUserRequest("Test", "password", "First", "Last", "test@example.com")))
                .isEqualTo(new UserDTO(12L, "First", "Last", "test@example.com"));
    }

    @Test
    void deletionMarksUserDeletedWithoutRemovingTheirRecord() {
        User user = new User();
        user.setId(1L);
        user.setFirstName("First");
        user.setLastName("Last");
        user.setEmail("test@example.com");
        user.setUserStatus(UserStatus.ACTIVE);
        when(users.getUserById(1L)).thenReturn(Optional.of(user));
        service.deleteUserById(1L);
        assertThat(user.getUserStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(user.getId()).isEqualTo(1L);
        verify(users, never()).delete(any());
        verify(users, never()).deleteById(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"read", "update", "delete"})
    void missingUsersThrowDomainException(String operation) {
        when(users.getUserById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> {
            switch (operation) {
                case "read" -> service.getUserById(1L);
                case "update" -> service.updateUser(new UpdateUserRequest(
                        1L, "Test", "password", "First", "Last", "test@example.com", UserStatus.ACTIVE));
                case "delete" -> service.deleteUserById(1L);
                default -> throw new AssertionError(operation);
            }
        }).isInstanceOf(UserNotFoundException.class);
        verify(users, never()).save(any());
    }
}
