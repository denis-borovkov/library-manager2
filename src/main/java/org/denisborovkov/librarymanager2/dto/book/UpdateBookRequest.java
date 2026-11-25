package org.denisborovkov.librarymanager2.dto.book;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateBookRequest(@NotNull UUID id, @NotBlank String title, @NotBlank String author) {
}
