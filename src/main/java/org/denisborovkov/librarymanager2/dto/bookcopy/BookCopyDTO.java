package org.denisborovkov.librarymanager2.dto.bookcopy;

import org.denisborovkov.librarymanager2.dto.book.BookDTO;
import org.denisborovkov.librarymanager2.enums.BookCopyStatus;

public record BookCopyDTO(BookCopyStatus bookCopyStatus, BookDTO bookDTO) {
}
