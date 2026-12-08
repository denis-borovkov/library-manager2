package org.denisborovkov.librarymanager2.service;

import java.util.UUID;

import org.denisborovkov.librarymanager2.dto.reader.*;
import org.denisborovkov.librarymanager2.enums.ReaderStatus;
import org.denisborovkov.librarymanager2.exception.ReaderNotFoundException;
import org.denisborovkov.librarymanager2.mappers.ReaderMapperImpl;
import org.denisborovkov.librarymanager2.model.Reader;
import org.denisborovkov.librarymanager2.repository.ReaderRepository;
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
class ReaderServiceTests {
    @Mock
    ReaderRepository readers;
    @Mock PasswordEncoder passwordEncoder;
    private ReaderService service;
    private final UUID readerId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ReaderService(readers, new ReaderMapperImpl(), passwordEncoder);
    }

    @Test
    void newReadersAreActiveAndExposeGeneratedIdentity() {
        when(passwordEncoder.encode("password")).thenReturn("encodedPassword");
        when(readers.save(any(Reader.class))).thenAnswer(invocation -> {
            Reader reader = invocation.getArgument(0);
            assertThat(reader.getUserAccount().getReaderStatus()).isEqualTo(ReaderStatus.ACTIVE);
            assertThat(reader.getUserAccount().getPassword()).isEqualTo("encodedPassword");
            reader.setId(readerId);
            return reader;
        });
        assertThat(service.createReader(new CreateReaderRequest("Test", "password", "First", "Last", "test@example.com")))
                .isEqualTo(new ReaderDTO(readerId, "First", "Last", "test@example.com"));
    }

    @Test
    void deletionMarksReaderDeletedWithoutRemovingTheirRecord() {
        Reader reader = new Reader();
        reader.setId(readerId);
        reader.setFirstName("First");
        reader.setLastName("Last");
        reader.setEmail("test@example.com");
        reader.getUserAccount().setReaderStatus(ReaderStatus.ACTIVE);
        when(readers.findById(readerId)).thenReturn(Optional.of(reader));
        service.deleteReaderById(readerId);
        assertThat(reader.getUserAccount().getReaderStatus()).isEqualTo(ReaderStatus.DELETED);
        assertThat(reader.getId()).isEqualTo(readerId);
        verify(readers, never()).delete(any());
        verify(readers, never()).deleteById(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"read", "update", "delete"})
    void missingReadersThrowDomainException(String operation) {
        when(readers.findById(readerId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> {
            switch (operation) {
                case "read" -> service.getReaderById(readerId);
                case "update" -> service.updateReader(new UpdateReaderRequest(
                        readerId, "Test", "password", "First", "Last", "test@example.com", ReaderStatus.ACTIVE));
                case "delete" -> service.deleteReaderById(readerId);
                default -> throw new AssertionError(operation);
            }
        }).isInstanceOf(ReaderNotFoundException.class);
        verify(readers, never()).save(any());
    }
}
