package org.denisborovkov.librarymanager2.service;

import org.denisborovkov.librarymanager2.dto.loan.*;
import org.denisborovkov.librarymanager2.enums.*;
import org.denisborovkov.librarymanager2.exception.*;
import org.denisborovkov.librarymanager2.mappers.*;
import org.denisborovkov.librarymanager2.model.*;
import org.denisborovkov.librarymanager2.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanServiceTests {
    @Mock LoanRepository loans;
    @Mock BookRepository books;
    @Mock BookCopyRepository copies;
    @Mock
    ReaderRepository readers;
    private LoanService service;
    private Book book;
    private Reader reader;
    private BookCopy copy;
    private CreateLoanRequest request;

    @BeforeEach
    void setUp() {
        var bookMapper = new BookMapperImpl(new MetadataMapperImpl());
        var mapper = new LoanMapperImpl(new BookCopyMapperImpl(bookMapper), new ReaderMapperImpl());
        service = new LoanService(loans, books, copies, readers, mapper);
        book = new Book();
        book.setId(UUID.randomUUID());
        book.setTitle("Book");
        book.setAuthor("Author");
        reader = new Reader();
        reader.setId(UUID.randomUUID());
        copy = new BookCopy();
        copy.setId(2L);
        book.addCopy(copy);
        request = new CreateLoanRequest(book.getId(), reader.getId(), 7);
    }

    @Test
    void missingBookStopsBorrowingBeforeOtherRepositoriesAreUsed() {
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(BookNotFoundException.class);
        verifyNoInteractions(readers, copies, loans);
    }

    @Test
    void missingReaderDoesNotReserveACopy() {
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.of(book));
        when(readers.findById(reader.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(ReaderNotFoundException.class);
        verifyNoInteractions(copies, loans);
    }

    @ParameterizedTest
    @EnumSource(value = ReaderStatus.class, names = {"INACTIVE", "DELETED"})
    void inactiveAndDeletedReadersCannotReserveCopies(ReaderStatus status) {
        reader.getUserAccount().setReaderStatus(status);
        existingBookAndReader();
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(InvalidReaderStateException.class);
        verifyNoInteractions(copies, loans);
    }

    @Test
    void noAvailableCopyDoesNotCreateALoan() {
        existingBookAndReader();
        when(copies.findFirstByBookIdAndBookCopyStatus(book.getId(), BookCopyStatus.AVAILABLE))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(BookCopyNotAvailableException.class);
        verifyNoInteractions(loans);
    }

    @Test
    void borrowingReservesCopyAndComputesDueDateFromBorrowingTime() {
        existingBookAndReader();
        when(copies.findFirstByBookIdAndBookCopyStatus(book.getId(), BookCopyStatus.AVAILABLE))
                .thenReturn(Optional.of(copy));
        UUID loanId = UUID.randomUUID();
        when(loans.save(any(Loan.class))).thenAnswer(invocation -> {
            Loan loan = invocation.getArgument(0);
            assertThat(loan.getReader()).isSameAs(reader);
            assertThat(loan.getBookCopy()).isSameAs(copy);
            assertThat(copy.getBookCopyStatus()).isEqualTo(BookCopyStatus.LOANED);
            assertThat(loan.getDueAt()).isEqualTo(loan.getBorrowedAt().plusDays(7));
            assertThat(loan.getReturnedAt()).isNull();
            loan.setId(loanId);
            return loan;
        });
        LocalDateTime before = LocalDateTime.now();
        LoanDTO result = service.createLoan(request);
        assertThat(result.id()).isEqualTo(loanId);
        assertThat(result.borrowedAt()).isBetween(before, LocalDateTime.now());
        assertThat(result.bookCopyDTO().bookDTO().id()).isEqualTo(book.getId());
        assertThat(result.reader().id()).isEqualTo(reader.getId());
    }

    @Test
    void missingLoanReadThrowsDomainException() {
        UUID id = UUID.randomUUID();
        when(loans.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getLoanById(id)).isInstanceOf(LoanNotFoundException.class);
    }

    @Test
    void missingLoanCannotBeExtended() {
        UUID id = UUID.randomUUID();
        when(loans.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.updateLoanPeriod(new UpdateLoanPeriodRequest(id, 3)))
                .isInstanceOf(LoanNotFoundException.class);
    }

    @Test
    void returnedLoanCannotBeExtendedAndDueDateStaysUnchanged() {
        Loan loan = loan();
        loan.setReturnedAt(LocalDateTime.now());
        LocalDateTime dueAt = loan.getDueAt();
        when(loans.findById(loan.getId())).thenReturn(Optional.of(loan));
        assertThatThrownBy(() -> service.updateLoanPeriod(new UpdateLoanPeriodRequest(loan.getId(), 3)))
                .isInstanceOf(LoanAlreadyReturnedException.class);
        assertThat(loan.getDueAt()).isEqualTo(dueAt);
    }

    @Test
    void extensionAddsDaysToExistingDueDateAndPreservesBorrowingDate() {
        Loan loan = loan();
        LocalDateTime dueAt = loan.getDueAt();
        LocalDateTime borrowedAt = loan.getBorrowedAt();
        when(loans.findById(loan.getId())).thenReturn(Optional.of(loan));
        LoanDTO result = service.updateLoanPeriod(new UpdateLoanPeriodRequest(loan.getId(), 3));
        assertThat(result.dueAt()).isEqualTo(dueAt.plusDays(3));
        assertThat(result.borrowedAt()).isEqualTo(borrowedAt);
        assertThat(copy.getBookCopyStatus()).isEqualTo(BookCopyStatus.AVAILABLE);
    }

    private void existingBookAndReader() {
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.of(book));
        when(readers.findById(reader.getId())).thenReturn(Optional.of(reader));
    }

    private Loan loan() {
        LocalDateTime borrowedAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        return Loan.builder().id(UUID.randomUUID()).bookCopy(copy).reader(reader)
                .borrowedAt(borrowedAt).dueAt(borrowedAt.plusDays(7)).build();
    }
}
