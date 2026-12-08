package org.denisborovkov.librarymanager2.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.exception.InvalidReservationStatusException;
import org.denisborovkov.librarymanager2.exception.ReservationIsAlreadyExpiredException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "book_reservations")
public class BookReservation {

    private static final Duration RESERVATION_DURATION =
            Duration.ofHours(48);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uuid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Reader reader;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_copy_id", nullable = false)
    private BookCopy bookCopy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus reservationStatus;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    public BookReservation(Reader reader, BookCopy bookCopy, LocalDateTime now) {
        this.reader = Objects.requireNonNull(reader);
        this.bookCopy = Objects.requireNonNull(bookCopy);
        this.reservationStatus = ReservationStatus.ACTIVE;
        this.createdAt = now;
        this.expiresAt = now.plus(RESERVATION_DURATION);
    }

    public boolean isExpired(LocalDateTime now) {
        return reservationStatus == ReservationStatus.ACTIVE
                && !expiresAt.isAfter(now);
    }

    public void cancel(LocalDateTime now) {
        if (reservationStatus != ReservationStatus.ACTIVE) {
            throw new InvalidReservationStatusException();
        }
        if (isExpired(now)) {
            throw new ReservationIsAlreadyExpiredException();
        }
        this.reservationStatus = ReservationStatus.CANCELLED;
    }
}
