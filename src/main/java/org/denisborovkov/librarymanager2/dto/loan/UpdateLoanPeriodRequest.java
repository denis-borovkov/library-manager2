package org.denisborovkov.librarymanager2.dto.loan;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateLoanPeriodRequest(@NotNull UUID loanId, @NotNull @Min(1) @Max(30) Integer period) {
}
