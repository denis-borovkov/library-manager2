package org.denisborovkov.librarymanager2.dto;

import jakarta.validation.constraints.NotNull;

public record BookReservationRequest(@NotNull Long bookCopyId) {
}
