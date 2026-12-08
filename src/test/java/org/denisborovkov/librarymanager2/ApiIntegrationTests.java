package org.denisborovkov.librarymanager2;

import org.denisborovkov.librarymanager2.dto.BookReservationRequest;
import org.denisborovkov.librarymanager2.dto.book.CreateBookRequest;
import org.denisborovkov.librarymanager2.dto.loan.CreateLoanRequest;
import org.denisborovkov.librarymanager2.dto.reader.CreateReaderRequest;
import org.denisborovkov.librarymanager2.enums.*;
import org.denisborovkov.librarymanager2.exception.BookCopyNotAvailableException;
import org.denisborovkov.librarymanager2.model.*;
import org.denisborovkov.librarymanager2.repository.*;
import org.denisborovkov.librarymanager2.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api-integration-tests;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
class ApiIntegrationTests {
    @Autowired WebApplicationContext context;
    @Autowired BookService bookService;
    @Autowired
    ReaderService readerService;
    @Autowired LoanService loanService;
    @Autowired ReservationService reservationService;
    @Autowired BookReservationRepository reservations;
    @Autowired BookRepository books;
    @Autowired BookCopyRepository copies;
    @Autowired LoanRepository loans;
    @Autowired
    ReaderRepository readers;
    @Autowired PlatformTransactionManager transactionManager;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reservations.deleteAll();
        loans.deleteAll();
        books.deleteAll();
        readers.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(user("staff").roles("ADMIN")).with(csrf()))
                .apply(springSecurity()).build();
    }

    static Stream<Arguments> invalidRequests() {
        String id = UUID.randomUUID().toString();
        return Stream.of(
                Arguments.of("/api/books", "{\"title\":\" \",\"author\":\"Author\",\"quantity\":1,\"pageCount\":100}"),
                Arguments.of("/api/books", "{\"title\":\"Title\",\"author\":\"\",\"quantity\":1,\"pageCount\":100}"),
                Arguments.of("/api/books", "{\"title\":\"Title\",\"author\":\"Author\",\"quantity\":1,\"pageCount\":-1}"),
                Arguments.of("/api/v1/readers/create", "{\"firstName\":\"\",\"lastName\":\"Reader\",\"email\":\"a@example.com\"}"),
                Arguments.of("/api/v1/readers/create", "{\"firstName\":\"First\",\"lastName\":\"Reader\",\"email\":\"invalid\"}"),
                Arguments.of("/api/v1/loans/create", "{\"bookId\":\"" + id + "\",\"readerId\":\"" + id + "\"}"),
                Arguments.of("/api/v1/loans/create", "{\"bookId\":\"" + id + "\",\"readerId\":\"" + id + "\",\"period\":0}"),
                Arguments.of("/api/v1/loans/create", "{\"bookId\":\"" + id + "\",\"readerId\":\"" + id + "\",\"period\":31}"),
                Arguments.of("/api/v1/loans/create", "{\"readerId\":\"" + id + "\",\"period\":7}"),
                Arguments.of("/api/v1/loans/create", "{\"bookId\":\"" + id + "\",\"period\":7}"));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void invalidCreationRequestsReturn400WithoutWritingData(String path, String body) throws Exception {
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        assertThat(books.count()).isZero();
        assertThat(copies.count()).isZero();
        assertThat(readers.count()).isZero();
        assertThat(loans.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "31"})
    void invalidExtensionDoesNotChangePersistedDueDate(String period) throws Exception {
        var loan = borrow();
        LocalDateTime dueAt = loans.findById(loan).orElseThrow().getDueAt();
        mvc.perform(patch("/api/v1/loans/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loanId\":\"%s\",\"period\":%s}".formatted(loan, period)))
                .andExpect(status().isBadRequest());
        assertThat(loans.findById(loan).orElseThrow().getDueAt()).isEqualTo(dueAt);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/books/", "/api/v1/loans/", "/api/v1/readers/reader/"})
    void missingResourceReturnsProblemDetail(String path) throws Exception {
        String id = UUID.randomUUID().toString();
        mvc.perform(get(path + id)).andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    void missingBookUsesRequestedRussianLocale() throws Exception {
        mvc.perform(get("/api/books/" + UUID.randomUUID()).locale(Locale.forLanguageTag("ru-RU")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ресурс не найден"))
                .andExpect(jsonPath("$.detail").value("Запрашиваемая книга отсутствует в библиотеке"));
    }

    @ParameterizedTest
    @EnumSource(value = ReaderStatus.class, names = {"INACTIVE", "DELETED"})
    void rejectedReaderStateReturnsProblemDetailAndLeavesCopyAvailable(ReaderStatus state) throws Exception {
        UUID bookId = createBook("Book", 1);
        UUID readerId = createReader();
        readerService.changeReaderStatus(readerId, state);
        mvc.perform(post("/api/v1/loans/create").contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(bookId, readerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad request"));
        assertThat(loans.count()).isZero();
        assertThat(copies.findAll()).singleElement()
                .extracting(BookCopy::getBookCopyStatus).isEqualTo(BookCopyStatus.AVAILABLE);
    }

    @Test
    void missingBorrowerRollsBackWithoutReservingCopy() throws Exception {
        UUID bookId = createBook("Book", 1);
        mvc.perform(post("/api/v1/loans/create").contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(bookId, UUID.randomUUID())))
                .andExpect(status().isNotFound());
        assertThat(loans.count()).isZero();
        assertThat(copies.findAll()).singleElement()
                .extracting(BookCopy::getBookCopyStatus).isEqualTo(BookCopyStatus.AVAILABLE);
    }

    @Test
    void rollbackAfterLoanCreationRestoresCopyAvailability() {
        UUID bookId = createBook("Rollback", 1);
        UUID readerId = createReader();
        var transaction = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            loanService.createLoan(new CreateLoanRequest(bookId, readerId, 7));
            loans.flush();
            throw new IllegalStateException("Abort transaction");
        })).isInstanceOf(IllegalStateException.class).hasMessage("Abort transaction");
        assertThat(loans.count()).isZero();
        assertThat(copies.findAll()).singleElement()
                .extracting(BookCopy::getBookCopyStatus).isEqualTo(BookCopyStatus.AVAILABLE);
        assertThat(loanService.createLoan(new CreateLoanRequest(bookId, readerId, 7)).id()).isNotNull();
    }

    @Test
    void exhaustedBookReturns404AndRetainsOriginalLoan() throws Exception {
        UUID loanId = borrow();
        BookCopy copy = copies.findAll().getFirst();
        var original = loanService.getLoanById(loanId);
        mvc.perform(post("/api/v1/loans/create").contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(original.bookCopyDTO().bookDTO().id(), original.reader().id())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Available book copies not found"));
        assertThat(loans.count()).isEqualTo(1);
        assertThat(copies.findById(copy.getId()).orElseThrow().getBookCopyStatus()).isEqualTo(BookCopyStatus.LOANED);
    }

    @Test
    void returnedLoanExtensionReturns400WithoutChangingStoredDates() throws Exception {
        UUID id = borrow();
        Loan loan = loans.findById(id).orElseThrow();
        LocalDateTime dueAt = loan.getDueAt();
        LocalDateTime returnedAt = dueAt.minusDays(1);
        loan.setReturnedAt(returnedAt);
        loans.save(loan);
        mvc.perform(patch("/api/v1/loans/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loanId\":\"%s\",\"period\":3}".formatted(id)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Cannot update period of a completed loan"));
        Loan stored = loans.findById(id).orElseThrow();
        assertThat(stored.getDueAt()).isEqualTo(dueAt);
        assertThat(stored.getReturnedAt()).isEqualTo(returnedAt);
    }

    @Test
    void extensionCommitsNewDueDateAndPreservesOtherDates() throws Exception {
        UUID id = borrow();
        Loan before = loans.findById(id).orElseThrow();
        mvc.perform(patch("/api/v1/loans/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loanId\":\"%s\",\"period\":3}".formatted(id)))
                .andExpect(status().isOk());
        Loan after = loans.findById(id).orElseThrow();
        assertThat(after.getDueAt()).isEqualTo(before.getDueAt().plusDays(3));
        assertThat(after.getBorrowedAt()).isEqualTo(before.getBorrowedAt());
        assertThat(after.getReturnedAt()).isNull();
    }

    @Test
    void readerDeletionPersistsSoftDeleteAndPreventsFurtherBorrowing() throws Exception {
        UUID id = createReader();
        mvc.perform(delete("/api/v1/readers/delete").param("id", id.toString()))
                .andExpect(status().isNoContent());
        new TransactionTemplate(transactionManager).executeWithoutResult(tx ->
                assertThat(readers.findById(id).orElseThrow().getUserAccount().getReaderStatus())
                        .isEqualTo(ReaderStatus.DELETED));
        UUID bookId = createBook("Book", 1);
        mvc.perform(post("/api/v1/loans/create").contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(bookId, id)))
                .andExpect(status().isBadRequest());
        assertThat(loans.count()).isZero();
    }

    @Test
    void bookPaginationReturnsSortedContentAndPageMetadata() throws Exception {
        createBook("Alpha", 0);
        UUID bravo = createBook("Bravo", 0);
        createBook("Charlie", 0);
        mvc.perform(get("/api/books").param("page", "1").param("size", "1").param("sort", "title,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(bravo.toString()))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(3));
    }

    @Test
    void emptyLoanAndReaderPagesSerializeWithoutEntities() throws Exception {
        for (String path : List.of("/api/v1/loans", "/api/v1/readers")) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.page.totalElements").value(0));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void concurrentBorrowersCannotLoanTheSameCopy(int quantity) throws Exception {
        UUID bookId = createBook("Shared", quantity);
        UUID firstReader = createReader();
        UUID secondReader = createReader("second");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (UUID readerId : List.of(firstReader, secondReader)) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("Start timed out");
                    try {
                        loanService.createLoan(new CreateLoanRequest(bookId, readerId, 7));
                        return true;
                    } catch (BookCopyNotAvailableException expected) {
                        return false;
                    }
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            int successes = 0;
            for (Future<Boolean> result : results) {
                if (result.get(15, TimeUnit.SECONDS)) successes++;
            }
            assertThat(successes).isEqualTo(quantity);
            assertThat(loans.count()).isEqualTo(quantity);
            assertThat(copies.findAll()).hasSize(quantity).allSatisfy(copy ->
                    assertThat(copy.getBookCopyStatus()).isEqualTo(BookCopyStatus.LOANED));
            // Hibernate exposes proxy identifiers without initializing detached associations.
            var copyIds = loans.findAll().stream().map(loan -> loan.getBookCopy().getId()).toList();
            assertThat(copyIds).doesNotHaveDuplicates();
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @ParameterizedTest
    @EnumSource(value = BookCopyStatus.class, names = {"RESERVED", "LOANED"})
    void expirationOnlyReleasesReservedCopies(BookCopyStatus currentStatus) {
        createBook("Reserved book", 1);
        createReader();
        Long copyId = copies.findAll().getFirst().getId();
        var dto = reservationService.createReservation("test", new BookReservationRequest(copyId));
        assertThat(dto.bookCopyId()).isEqualTo(copyId);
        assertThat(dto.reservationStatus()).isEqualTo(ReservationStatus.ACTIVE);

        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            var reservation = reservations.findById(dto.uuid()).orElseThrow();
            reservation.setExpiresAt(LocalDateTime.now().minusMinutes(1));
            reservation.getBookCopy().setBookCopyStatus(currentStatus);
        });
        reservationService.expireReservations();

        assertThat(reservations.findById(dto.uuid()).orElseThrow().getReservationStatus())
                .isEqualTo(ReservationStatus.EXPIRED);
        assertThat(copies.findById(copyId).orElseThrow().getBookCopyStatus())
                .isEqualTo(currentStatus == BookCopyStatus.RESERVED ? BookCopyStatus.AVAILABLE : currentStatus);
    }

    private UUID borrow() {
        return loanService.createLoan(new CreateLoanRequest(createBook("Book", 1), createReader(), 7)).id();
    }

    private UUID createBook(String title, int quantity) {
        return bookService.createBook(new CreateBookRequest(title, "Author", quantity, null, null, 100)).id();
    }

    private UUID createReader() {
        return createReader("test");
    }

    private UUID createReader(String username) {
        return readerService.createReader(new CreateReaderRequest(username, "password", "Test", "Reader", "reader@example.com")).id();
    }

    private String loanJson(UUID bookId, UUID readerId) {
        return "{\"bookId\":\"%s\",\"readerId\":\"%s\",\"period\":7}".formatted(bookId, readerId);
    }
}
