package org.denisborovkov.librarymanager2.dto.book;

import java.util.UUID;

public record BookDTO(UUID id, String title, String author, int totalBookCopies, long availableBookCopies) {
}
