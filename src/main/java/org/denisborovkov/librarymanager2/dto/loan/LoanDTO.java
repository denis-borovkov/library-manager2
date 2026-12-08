package org.denisborovkov.librarymanager2.dto.loan;

import org.denisborovkov.librarymanager2.dto.bookcopy.BookCopyDTO;
import org.denisborovkov.librarymanager2.dto.reader.ReaderDTO;

import java.time.LocalDateTime;
import java.util.UUID;

public record LoanDTO(UUID id, BookCopyDTO bookCopyDTO, ReaderDTO reader, LocalDateTime borrowedAt, LocalDateTime dueAt) {
}
