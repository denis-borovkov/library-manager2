package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.security.CurrentUserProvider;
import org.denisborovkov.librarymanager2.dto.BookReservationRequest;
import org.denisborovkov.librarymanager2.dto.reservation.ReservationDTO;
import org.denisborovkov.librarymanager2.enums.BookStatus;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.exception.*;
import org.denisborovkov.librarymanager2.mappers.BookReservationMapper;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.BookReservationRepository;
import org.denisborovkov.librarymanager2.repository.BookCopyRepository;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReservationService {

    private final CurrentUserProvider currentUserProvider;
    private final UserRepository userRepository;
    private final BookCopyRepository bookCopyRepository;
    private final BookReservationRepository bookReservationRepository;
    private final BookReservationMapper reservationMapper;

    @Transactional
    public ReservationDTO createReservation(String username, BookReservationRequest request) {

        log.debug("Creating reservation: copyId={}", request.bookCopyId());

        User user = userRepository.findUserByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Reservation creation rejected: user not found, copyId={}", request.bookCopyId());
                    return new UserNotFoundException();
                });

        BookCopy bookCopy = bookCopyRepository
                .findByIdForUpdate(request.bookCopyId())
                .orElseThrow(() -> {
                    log.warn("Reservation creation rejected: copy not found, copyId={}", request.bookCopyId());
                    return new BookCopyNotAvailableException();
                });

        if (bookCopy.getBookStatus() != BookStatus.AVAILABLE) {
            log.warn("Reservation creation rejected: copyId={}, status={}", request.bookCopyId(), bookCopy.getBookStatus());
            throw new BookCopyNotAvailableException();
        }

        boolean alreadyReserved = bookReservationRepository
                .existsByBookCopyAndReservationStatusIn(
                        bookCopy,
                        List.of(ReservationStatus.ACTIVE));

        if (alreadyReserved) {
            log.warn("Reservation creation rejected: active reservation exists, copyId={}", request.bookCopyId());
            throw new BookCopyAlreadyReservedException();
        }

        BookReservation reservation =
                new BookReservation(user, bookCopy, LocalDateTime.now());

        bookCopy.setBookStatus(BookStatus.RESERVED);
        bookReservationRepository.save(reservation);

        log.info("Reservation created: reservationId={}, copyId={}, userId={}",
                reservation.getUuid(), request.bookCopyId(), user.getId());

        return reservationMapper.toDTO(reservation);
    }

    @Transactional
    public ReservationDTO cancelReservation(UUID reservationId) {

        log.debug("Cancelling book reservation: reservationId={}", reservationId);

        BookReservation reservation = bookReservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> {
                            log.warn("Reservation cancellation rejected: reservation not found, reservationId={}",
                                    reservationId);
                            return new ReservationNotFoundException();
                        }
                );

        Long currentUserId = currentUserProvider.getCurrentUser().getId();
        LocalDateTime now = LocalDateTime.now();

        if (!reservation.getUser().getId().equals(currentUserId)) {
            log.warn(
                    "Reservation cancellation rejected: access denied, "
                            + "reservationId={}, userId={}",
                    reservationId,
                    currentUserId
            );
            throw new AccessDeniedException("Access denied");
        }

        if (reservation.getReservationStatus() != ReservationStatus.ACTIVE) {
            log.warn("Reservation cancellation rejected: invalid reservation status, reservationId={}",
                    reservationId);
            throw new InvalidReservationStatusException();
        }

        if (reservation.isExpired(now)) {
            log.warn("Reservation cancellation rejected: reservation is already expired, reservationId={}",
                    reservationId);
            throw new ReservationIsAlreadyExpiredException();
        }

        reservation.cancel(now);
        reservation.getBookCopy().setBookStatus(BookStatus.AVAILABLE);

        log.info("Reservation cancelled: reservationId={}, userId={}",
                reservationId, currentUserId);

        bookReservationRepository.save(reservation);
        return reservationMapper.toDTO(reservation);
    }

    @Transactional(readOnly = true)
    public Page<ReservationDTO> getReservationsPage(Pageable pageable) {
        log.debug("Fetching reservations: pageable={}", pageable);
        return bookReservationRepository.findAll(pageable)
                .map(reservationMapper::toDTO);
    }

    @Transactional
    public void expireReservations() {
        log.debug("Checking active reservations for expiration");

        LocalDateTime now = LocalDateTime.now();

        List<UUID> expiredReservations = bookReservationRepository.findExpiredReservationIds(
                ReservationStatus.ACTIVE, now);

        for (UUID id : expiredReservations) {
            BookReservation reservation = bookReservationRepository.findByIdForUpdate(id).orElse(null);
            if (reservation == null || !reservation.isExpired(now)) {
                continue;
            }

            BookCopy copy = bookCopyRepository.findByIdForUpdate(reservation.getBookCopy().getId())
                    .orElseThrow(BookCopyNotAvailableException::new);
            reservation.setReservationStatus(ReservationStatus.EXPIRED);
            if (copy.getBookStatus() == BookStatus.RESERVED) {
                copy.setBookStatus(BookStatus.AVAILABLE);
            }
            log.info("Reservation expired: reservationId={}, copyId={}", id, copy.getId());
        }
    }
}
