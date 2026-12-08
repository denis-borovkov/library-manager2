package org.denisborovkov.librarymanager2.dto.metadata;

import jakarta.validation.constraints.PositiveOrZero;

import java.time.Year;

public record BookMetadataDTO(String isbn,
                              Year publicationYear,
                              @PositiveOrZero Integer pageCount) {
}
