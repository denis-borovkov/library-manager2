package org.denisborovkov.librarymanager2.repository;

import jakarta.persistence.LockModeType;
import org.denisborovkov.librarymanager2.dto.reservation.ReservationDTO;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
    SELECT r
    FROM BookReservation r
    WHERE r.reservationStatus = :status
    AND r.expiresAt <= :now
    """)
    List<BookReservation> findExpiredReservations(
            @Param("status") ReservationStatus status,
            @Param("now") LocalDateTime now
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
             SELECT br FROM BookReservation br WHERE br.uuid = :reservationId
            """)
    Optional<BookReservation> findByIdForUpdate(UUID reservationId);

    Page<BookReservation> findAll(Pageable pageable);
}
