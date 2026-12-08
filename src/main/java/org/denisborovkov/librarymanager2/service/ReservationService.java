package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.enums.BookCopyStatus;
import org.denisborovkov.librarymanager2.model.Reader;
import org.denisborovkov.librarymanager2.security.CurrentUserProvider;
import org.denisborovkov.librarymanager2.dto.BookReservationRequest;
import org.denisborovkov.librarymanager2.dto.reservation.ReservationDTO;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.exception.*;
import org.denisborovkov.librarymanager2.mappers.BookReservationMapper;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.denisborovkov.librarymanager2.repository.BookReservationRepository;
import org.denisborovkov.librarymanager2.repository.BookCopyRepository;
import org.denisborovkov.librarymanager2.repository.ReaderRepository;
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
    private final ReaderRepository readerRepository;
    private final BookCopyRepository bookCopyRepository;
    private final BookReservationRepository bookReservationRepository;
    private final BookReservationMapper reservationMapper;

    @Transactional
    public ReservationDTO createReservation(String username, BookReservationRequest request) {

        log.debug("Creating reservation: copyId={}", request.bookCopyId());

        Reader reader = readerRepository.findByUserAccount_Username(username)
                .orElseThrow(() -> {
                    log.warn("Reservation creation rejected: reader not found, copyId={}", request.bookCopyId());
                    return new ReaderNotFoundException();
                });

        BookCopy bookCopy = bookCopyRepository
                .findByIdForUpdate(request.bookCopyId())
                .orElseThrow(() -> {
                    log.warn("Reservation creation rejected: copy not found, copyId={}", request.bookCopyId());
                    return new BookCopyNotAvailableException();
                });

        if (bookCopy.getBookCopyStatus() != BookCopyStatus.AVAILABLE) {
            log.warn("Reservation creation rejected: copyId={}, status={}", request.bookCopyId(), bookCopy.getBookCopyStatus());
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
                new BookReservation(reader, bookCopy, LocalDateTime.now());

        bookCopy.setBookCopyStatus(BookCopyStatus.RESERVED);
        bookReservationRepository.save(reservation);

        log.info("Reservation created: reservationId={}, copyId={}, readerId={}",
                reservation.getUuid(), request.bookCopyId(), reader.getId());

        return reservationMapper.toDto(reservation);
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

        UUID accountId = currentUserProvider.getCurrentUser().getAccountId();
        LocalDateTime now = LocalDateTime.now();

        if (!reservation.getReader().getUserAccount().getId().equals(accountId)) {
            log.warn(
                    "Reservation cancellation rejected: access denied, "
                            + "reservationId={}, accountId={}",
                    reservationId,
                    accountId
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
        reservation.getBookCopy().setBookCopyStatus(BookCopyStatus.AVAILABLE);

        log.info("Reservation cancelled: reservationId={}, accountId={}",
                reservationId, accountId);

        bookReservationRepository.save(reservation);
        return reservationMapper.toDto(reservation);
    }

    @Transactional(readOnly = true)
    public Page<ReservationDTO> getReservationsPage(Pageable pageable) {
        log.debug("Fetching reservations: pageable={}", pageable);
        return bookReservationRepository.findAll(pageable)
                .map(reservationMapper::toDto);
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
            if (copy.getBookCopyStatus() == BookCopyStatus.RESERVED) {
                copy.setBookCopyStatus(BookCopyStatus.AVAILABLE);
            }
            log.info("Reservation expired: reservationId={}, copyId={}", id, copy.getId());
        }
    }
}
