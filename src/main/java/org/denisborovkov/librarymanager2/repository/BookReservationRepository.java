package org.denisborovkov.librarymanager2.repository;

import jakarta.persistence.LockModeType;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookReservationRepository extends JpaRepository<BookReservation, UUID> {
    boolean existsByBookCopyAndReservationStatusIn(
            BookCopy bookCopy,
            Collection<ReservationStatus> statuses
    );

    @Query("""
    SELECT r.uuid FROM BookReservation r
    WHERE r.reservationStatus = :status
    AND r.expiresAt <= :now
    ORDER BY r.uuid
    """)
    List<UUID> findExpiredReservationIds(
            ReservationStatus status,
            LocalDateTime now
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
             SELECT br
             FROM BookReservation br
             WHERE br.uuid = :reservationId
            """)
    Optional<BookReservation> findByIdForUpdate(UUID reservationId);

    @NullMarked
    Page<BookReservation> findAll(Pageable pageable);
}
