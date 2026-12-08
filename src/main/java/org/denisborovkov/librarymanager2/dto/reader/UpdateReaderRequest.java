package org.denisborovkov.librarymanager2.dto.reader;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.denisborovkov.librarymanager2.enums.ReaderStatus;

public record UpdateReaderRequest(
        @NotNull UUID id,
        @NotBlank String username,
        @NotBlank String password,
        @NotBlank String firstName,
        @NotBlank String lastName,
        @Email String email,
        ReaderStatus readerStatus) {
}
