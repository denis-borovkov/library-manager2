package org.denisborovkov.librarymanager2.dto.book;

import java.util.UUID;

public record CreateBookResponse(UUID id, String title, String author) {
}
