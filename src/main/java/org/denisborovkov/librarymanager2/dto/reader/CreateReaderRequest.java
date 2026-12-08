package org.denisborovkov.librarymanager2.dto.reader;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateReaderRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @Pattern(regexp = "^\\+?[\\d\\s\\-().]{7,20}$") String phone) {
}
