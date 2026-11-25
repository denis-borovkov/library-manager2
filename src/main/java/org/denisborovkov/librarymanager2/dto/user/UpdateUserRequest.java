package org.denisborovkov.librarymanager2.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.denisborovkov.librarymanager2.enums.UserRole;
import org.denisborovkov.librarymanager2.enums.UserStatus;

public record UpdateUserRequest(
        @NotNull Long id,
        @NotBlank String username,
        @NotBlank String password,
        @NotBlank String firstName,
        @NotBlank String lastName,
        @Email String email,
        UserStatus userStatus) {
}
