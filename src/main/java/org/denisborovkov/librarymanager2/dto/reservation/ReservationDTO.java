package org.denisborovkov.librarymanager2.dto.reservation;

import org.denisborovkov.librarymanager2.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReservationDTO(UUID uuid,
                             Long bookCopyId,
                             ReservationStatus reservationStatus,
                             LocalDateTime createdAt,
                             LocalDateTime expiresAt) {
}
