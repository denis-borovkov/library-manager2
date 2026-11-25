package org.denisborovkov.librarymanager2.repository;

import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.UUID;

@Repository
public interface BookReservationRepository extends JpaRepository<BookReservation, UUID> {
    boolean existsByBookCopyAndReservationStatusIn(
            BookCopy bookCopy,
            Collection<ReservationStatus> statuses
    );
}
