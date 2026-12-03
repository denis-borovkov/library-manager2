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
    @Mock UserRepository users;
    private LoanService service;
    private Book book;
    private User user;
    private BookCopy copy;
    private CreateLoanRequest request;

    @BeforeEach
    void setUp() {
        var bookMapper = new BookMapperImpl(new MetadataMapperImpl());
        var mapper = new LoanMapperImpl(new BookCopyMapperImpl(bookMapper), new UserMapperImpl());
        service = new LoanService(loans, books, copies, users, mapper);
        book = new Book();
        book.setId(UUID.randomUUID());
        book.setTitle("Book");
        book.setAuthor("Author");
        user = new User();
        user.setId(1L);
        copy = new BookCopy();
        copy.setId(2L);
        book.addCopy(copy);
        request = new CreateLoanRequest(book.getId(), user.getId(), 7);
    }

    @Test
    void missingBookStopsBorrowingBeforeOtherRepositoriesAreUsed() {
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(BookNotFoundException.class);
        verifyNoInteractions(users, copies, loans);
    }

    @Test
    void missingUserDoesNotReserveACopy() {
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.of(book));
        when(users.findById(user.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(copies, loans);
    }

    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"INACTIVE", "DELETED"})
    void inactiveAndDeletedUsersCannotReserveCopies(UserStatus status) {
        user.setUserStatus(status);
        existingBookAndUser();
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(InvalidUserStateException.class);
        verifyNoInteractions(copies, loans);
    }

    @Test
    void noAvailableCopyDoesNotCreateALoan() {
        existingBookAndUser();
        when(copies.findFirstByBookIdAndBookStatus(book.getId(), BookStatus.AVAILABLE))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createLoan(request)).isInstanceOf(BookCopyNotAvailableException.class);
        verifyNoInteractions(loans);
    }

    @Test
    void borrowingReservesCopyAndComputesDueDateFromBorrowingTime() {
        existingBookAndUser();
        when(copies.findFirstByBookIdAndBookStatus(book.getId(), BookStatus.AVAILABLE))
                .thenReturn(Optional.of(copy));
        UUID loanId = UUID.randomUUID();
        when(loans.save(any(Loan.class))).thenAnswer(invocation -> {
            Loan loan = invocation.getArgument(0);
            assertThat(loan.getUser()).isSameAs(user);
            assertThat(loan.getBookCopy()).isSameAs(copy);
            assertThat(copy.getBookStatus()).isEqualTo(BookStatus.LOANED);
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
        assertThat(result.user().id()).isEqualTo(user.getId());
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
        assertThat(copy.getBookStatus()).isEqualTo(BookStatus.AVAILABLE);
    }

    private void existingBookAndUser() {
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.of(book));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
    }

    private Loan loan() {
        LocalDateTime borrowedAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        return Loan.builder().id(UUID.randomUUID()).bookCopy(copy).user(user)
                .borrowedAt(borrowedAt).dueAt(borrowedAt.plusDays(7)).build();
    }
}
