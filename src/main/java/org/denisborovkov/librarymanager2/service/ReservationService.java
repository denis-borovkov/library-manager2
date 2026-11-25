package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.BookReservationRequest;
import org.denisborovkov.librarymanager2.enums.BookStatus;
import org.denisborovkov.librarymanager2.enums.ReservationStatus;
import org.denisborovkov.librarymanager2.exception.BookCopyAlreadyReservedException;
import org.denisborovkov.librarymanager2.exception.BookCopyNotAvailableException;
import org.denisborovkov.librarymanager2.exception.UserNotFoundException;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.BookCopyRepository;
import org.denisborovkov.librarymanager2.repository.BookReservationRepository;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final UserRepository userRepository;
    private final BookCopyRepository bookCopyRepository;
    private final BookReservationRepository bookReservationRepository;

    @Transactional
    public BookReservation createReservation(String username, BookReservationRequest request) {

        User user = userRepository.findUserByUsername(username)
                .orElseThrow(UserNotFoundException::new);

        BookCopy bookCopy = bookCopyRepository
                .findByIdForUpdate(request.bookCopyId())
                .orElseThrow(BookCopyNotAvailableException::new);

        if (bookCopy.getBookStatus() != BookStatus.AVAILABLE) {
            throw new BookCopyNotAvailableException();
        }

        boolean alreadyReserved = bookReservationRepository
                .existsByBookCopyAndReservationStatusIn(
                        bookCopy,
                        List.of(ReservationStatus.ACTIVE,
                                ReservationStatus.READY));

        if (alreadyReserved) {
            throw new BookCopyAlreadyReservedException();
        }

        BookReservation reservation =
                new BookReservation(user, bookCopy);

        bookCopy.setBookStatus(BookStatus.RESERVED);

        return bookReservationRepository.save(reservation);
    }
}
