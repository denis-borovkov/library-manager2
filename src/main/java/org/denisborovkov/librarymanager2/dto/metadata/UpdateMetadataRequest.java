package org.denisborovkov.librarymanager2.dto.metadata;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.Year;
import java.util.UUID;

public record UpdateMetadataRequest(@NotNull UUID publicId,
                                    String isbn,
                                    Year publicationYear,
                                    @PositiveOrZero Integer pageCount) {
}
