package org.denisborovkov.librarymanager2.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "book_reservations")
public class BookReservation {

    private static final Duration RESERVATION_DURATION =
            Duration.ofHours(48);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uuid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_copy_id", nullable = false)
    private BookCopy bookCopy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus reservationStatus;

    @Column(nullable = false, updatable = false)
    private LocalDateTime reservationDate;

    @Column(nullable = false)
    private LocalDateTime reservedUntil;

    public BookReservation(User user, BookCopy bookCopy) {
        this.user = Objects.requireNonNull(user);
        this.bookCopy = Objects.requireNonNull(bookCopy);
        this.reservationStatus = ReservationStatus.ACTIVE;

        this.reservationDate = LocalDateTime.now();
        this.reservedUntil = reservationDate.plus(RESERVATION_DURATION);
    }

    public boolean isExpired(LocalDateTime now) {
        return reservationStatus == ReservationStatus.ACTIVE
                && !reservedUntil.isAfter(now);
    }
}
