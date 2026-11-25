package org.denisborovkov.librarymanager2.dto.loan;

import org.denisborovkov.librarymanager2.dto.bookcopy.BookCopyDTO;
import org.denisborovkov.librarymanager2.dto.user.UserDTO;

import java.time.LocalDateTime;
import java.util.UUID;

public record LoanDto(UUID id, BookCopyDTO bookCopyDTO, UserDTO user, LocalDateTime borrowedAt, LocalDateTime dueAt) {
}
