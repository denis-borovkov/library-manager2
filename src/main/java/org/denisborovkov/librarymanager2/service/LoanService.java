package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.dto.loan.CreateLoanRequest;
import org.denisborovkov.librarymanager2.dto.loan.LoanDTO;
import org.denisborovkov.librarymanager2.dto.loan.UpdateLoanPeriodRequest;
import org.denisborovkov.librarymanager2.enums.BookCopyStatus;
import org.denisborovkov.librarymanager2.enums.ReaderStatus;
import org.denisborovkov.librarymanager2.exception.*;
import org.denisborovkov.librarymanager2.mappers.LoanMapper;
import org.denisborovkov.librarymanager2.model.Book;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.Loan;
import org.denisborovkov.librarymanager2.model.Reader;
import org.denisborovkov.librarymanager2.repository.BookCopyRepository;
import org.denisborovkov.librarymanager2.repository.BookRepository;
import org.denisborovkov.librarymanager2.repository.LoanRepository;
import org.denisborovkov.librarymanager2.repository.ReaderRepository;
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
    private final ReaderRepository readerRepository;
    private final LoanMapper loanMapper;

    @Transactional
    public LoanDTO createLoan(CreateLoanRequest request) {

        log.debug("Creating loan: bookId={}, readerId={}, period={}",
                request.bookId(), request.readerId(), request.period());

        Book book = bookRepository.findByIdForUpdate(request.bookId())
                .orElseThrow(() -> {
                    log.warn("Loan creation rejected: book not found, bookId={}", request.bookId());
                    return new BookNotFoundException();
                });

        Reader reader = readerRepository.findById(request.readerId())
                .orElseThrow(() -> {
                    log.warn("Loan creation rejected: reader not found, readerId={}", request.readerId());
                    return new ReaderNotFoundException();
                });

        if (reader.getUserAccount().getReaderStatus() != ReaderStatus.ACTIVE) {
            log.warn("Loan creation rejected: readerId={}, status={}",
                    reader.getId(), reader.getUserAccount().getReaderStatus()
            );
            throw new InvalidReaderStateException();
        }

        BookCopy bookCopy = bookCopyRepository
                .findFirstByBookIdAndBookCopyStatus(book.getId(), BookCopyStatus.AVAILABLE)
                .orElseThrow(() -> {
                    log.warn("Loan creation rejected: no available copies, bookId={}", book.getId());
                    return new BookCopyNotAvailableException();
                });

        bookCopy.setBookCopyStatus(BookCopyStatus.LOANED);

        log.debug("Available book copy selected: copyId={}",
                bookCopy.getId());

        LocalDateTime now = LocalDateTime.now();

        Loan loan = loanMapper.toEntity(bookCopy, reader, now, now.plusDays(request.period()));

        Loan savedLoan = loanRepository.save(loan);

        log.info("Loan saved: loanId={}, bookId={}, copyId={}, readerId={}",
                savedLoan.getId(), book.getId(), bookCopy.getId(), reader.getId());

        return loanMapper.toDto(savedLoan);
    }

    @Transactional
    public LoanDTO returnLoan(UUID loanId) {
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
                    "loan.already.returned"
            );
        }
        Long bookCopyId = loan.getBookCopy().getId();

        BookCopy bookCopy = bookCopyRepository.findByIdForUpdate(bookCopyId)
                .orElseThrow(() -> {
                    log.warn("Loan returning rejected: book copy not found, bookCopyId={}", bookCopyId);
                    return new BookNotFoundException();
                });

        loan.setReturnedAt(LocalDateTime.now());
        bookCopy.setBookCopyStatus(BookCopyStatus.AVAILABLE);

        log.info(
                "Loan returned: loanId={}, copyId={}, readerId={}",
                loan.getId(),
                bookCopy.getId(),
                loan.getReader().getId()
        );

        return loanMapper.toDto(loan);
    }

    @Transactional(readOnly = true)
    public LoanDTO getLoanById(UUID uuid) {
        log.debug("Fetching loan: uuid={}", uuid);

        Loan loan = loanRepository.findById(uuid).orElseThrow(() -> {
            log.warn("Loan not found: uuid={}", uuid);
            return new LoanNotFoundException();
        });

        return loanMapper.toDto(loan);
    }

    @Transactional(readOnly = true)
    public Page<LoanDTO> getLoanPage(Pageable pageable) {
        log.debug("Fetching loans: pageable={}", pageable);

        return loanRepository.findAll(pageable).map(loanMapper::toDto);
    }

    @Transactional
    public LoanDTO updateLoanPeriod(UpdateLoanPeriodRequest request) {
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
                    "loan.completed.update");
        }

        LocalDateTime previousDueAt = loan.getDueAt();
        loan.setDueAt(previousDueAt.plusDays(request.period()));

        log.info("Loan period updated: loanId={}, extensionDays={}, previousDueAt={}, dueAt={}",
                loan.getId(), request.period(), previousDueAt, loan.getDueAt());

        return loanMapper.toDto(loan);
    }
}
