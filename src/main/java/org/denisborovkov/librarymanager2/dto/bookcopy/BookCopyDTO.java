package org.denisborovkov.librarymanager2.dto.bookcopy;

import org.denisborovkov.librarymanager2.dto.book.BookDTO;
import org.denisborovkov.librarymanager2.enums.BookStatus;

public record BookCopyDTO(BookStatus bookStatus, BookDTO bookDTO) {
}
