package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.dto.loan.CreateLoanRequest;
import org.denisborovkov.librarymanager2.dto.loan.LoanDto;
import org.denisborovkov.librarymanager2.dto.loan.UpdateLoanPeriodRequest;
import org.denisborovkov.librarymanager2.enums.BookStatus;
import org.denisborovkov.librarymanager2.enums.UserStatus;
import org.denisborovkov.librarymanager2.exception.*;
import org.denisborovkov.librarymanager2.mappers.LoanMapper;
import org.denisborovkov.librarymanager2.model.Book;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.Loan;
import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.BookCopyRepository;
import org.denisborovkov.librarymanager2.repository.BookRepository;
import org.denisborovkov.librarymanager2.repository.LoanRepository;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final BookCopyRepository bookCopyRepository;
    private final UserRepository userRepository;
    private final LoanMapper loanMapper;

    @Transactional
    public LoanDto createLoan(CreateLoanRequest request) {

        log.debug("Creating loan: bookId={}, userId={}, period={}",
                request.bookId(), request.userId(), request.period());

        Book book = bookRepository.findByIdForUpdate(request.bookId())
                .orElseThrow(() -> {
                    log.warn("Loan creation rejected: book not found, bookId={}", request.bookId());
                    return new BookNotFoundException();
                });

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> {
                    log.warn("Loan creation rejected: user not found, userId={}", request.userId());
                    return new UserNotFoundException();
                });

        if (user.getUserStatus() != UserStatus.ACTIVE) {
            log.warn("Loan creation rejected: userId={}, status={}", user.getId(), user.getUserStatus());
            throw new InvalidUserStateException("Deleted or inactive user cannot borrow books");
        }

        BookCopy bookCopy = bookCopyRepository
                .findFirstByBookIdAndBookStatus(book.getId(), BookStatus.AVAILABLE)
                .orElseThrow(() -> {
                    log.warn("Loan creation rejected: no available copies, bookId={}", book.getId());
                    return new BookCopyNotAvailableException();
                });

        bookCopy.setBookStatus(BookStatus.LOANED);

        log.debug("Available book copy selected: copyId={}",
                bookCopy.getId());

        LocalDateTime now = LocalDateTime.now();

        Loan loan = loanMapper.toEntity(bookCopy, user, now, now.plusDays(request.period()));

        Loan savedLoan = loanRepository.save(loan);

        log.info("Loan saved: loanId={}, bookId={}, copyId={}, userId={}",
                savedLoan.getId(), book.getId(), bookCopy.getId(), user.getId());

        return loanMapper.toDto(savedLoan);
    }

    @Transactional
    public LoanDto returnLoan(UUID loanId) {
        log.debug("Returning loan: loanId={}", loanId);

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> {
                    log.warn("Loan return rejected: loan not found: loanId={}", loanId);
                    return new LoanNotFoundException();
                });
        if (loan.getReturnedAt() != null) {
            log.warn(
                    "Loan return rejected: already returned: loanId={}, returnedAt={}",
                    loanId,
                    loan.getReturnedAt()
            );
            throw new LoanAlreadyReturnedException(
                    "Loan has already been returned"
            );
        }
        Long bookCopyId = loan.getBookCopy().getId();

        BookCopy bookCopy = bookCopyRepository.findByIdForUpdate(bookCopyId)
                .orElseThrow(() -> {
                    log.warn("Loan returning rejected: book copy not found, bookCopyId={}", bookCopyId);
                    return new BookNotFoundException();
                });

        loan.setReturnedAt(LocalDateTime.now());
        bookCopy.setBookStatus(BookStatus.AVAILABLE);

        log.info(
                "Loan returned: loanId={}, copyId={}, userId={}",
                loan.getId(),
                bookCopy.getId(),
                loan.getUser().getId()
        );

        return loanMapper.toDto(loan);
    }

    @Transactional(readOnly = true)
    public LoanDto getLoanById(UUID uuid) {
        log.debug("Fetching loan: uuid={}", uuid);

        Loan loan = loanRepository.findById(uuid).orElseThrow(() -> {
            log.warn("Loan not found: uuid={}", uuid);
            return new LoanNotFoundException();
        });

        return loanMapper.toDto(loan);
    }

    @Transactional(readOnly = true)
    public Page<LoanDto> getLoanPage(Pageable pageable) {
        log.debug("Fetching loans: pageable={}", pageable);

        return loanRepository.findAll(pageable).map(loanMapper::toDto);
    }

    @Transactional
    public LoanDto updateLoanPeriod(UpdateLoanPeriodRequest request) {
        log.debug("Updating loan period: loanId={}", request.loanId());

        if (request.period() < 1 || request.period() > 30) {
            log.warn("Invalid loan period: period={}", request.period());
            throw new InvalidLoanPeriodException();
        }

        Loan loan = loanRepository.findById(request.loanId())
                .orElseThrow(() -> {
                    log.warn("Loan not found: loanId={}", request.loanId());
                    return new LoanNotFoundException();
                });

        if (loan.getReturnedAt() != null) {
            log.warn("Loan extension rejected: loanId={}, already returned", loan.getId());
            throw new LoanAlreadyReturnedException(
                    "Cannot update period of a completed loan");
        }

        LocalDateTime previousDueAt = loan.getDueAt();
        loan.setDueAt(previousDueAt.plusDays(request.period()));

        log.info("Loan period updated: loanId={}, extensionDays={}, previousDueAt={}, dueAt={}",
                loan.getId(), request.period(), previousDueAt, loan.getDueAt());

        return loanMapper.toDto(loan);
    }
}
