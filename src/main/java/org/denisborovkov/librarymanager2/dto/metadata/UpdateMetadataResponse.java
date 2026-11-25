package org.denisborovkov.librarymanager2.dto.metadata;

import java.time.Year;

public record UpdateMetadataResponse(String isbn, Year publicationYear, Integer pageCount) {
}
