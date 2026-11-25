package org.denisborovkov.librarymanager2.dto.book;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.Year;

public record CreateBookRequest(
        @NotBlank String title,
        @NotBlank String author,
        @NotNull @PositiveOrZero Integer quantity,
        String isbn,
        Year publicationYear,
        @PositiveOrZero int pageCount) {
}
