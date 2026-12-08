package org.denisborovkov.librarymanager2.dto.loan;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateLoanRequest(
        @NotNull UUID bookId,
        @NotNull UUID readerId,
        @NotNull @Min(1) @Max(30) Integer period) {
}
