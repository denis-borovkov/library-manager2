package org.denisborovkov.librarymanager2.auth;

import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class AuthTest {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void saveTestUser() {
        User user = new User();
        user.setUsername("test");
        user.setPassword(
                passwordEncoder.encode(
                        "password")
        );
        userRepository.save(user);
    }

    @Test
    void shouldAuthenticateExistingUser() {

        Authentication token =
                UsernamePasswordAuthenticationToken
                        .unauthenticated(
                                "test",
                                "password");

        Authentication result = authenticationManager.authenticate(token);

        assertTrue(result.isAuthenticated());
        assertEquals("test", result.getName());
    }
}

