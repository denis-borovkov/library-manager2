package org.denisborovkov.librarymanager2.service;

import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataRequest;
import org.denisborovkov.librarymanager2.enums.BookStatus;
import org.denisborovkov.librarymanager2.exception.BookNotFoundException;
import org.denisborovkov.librarymanager2.mappers.*;
import org.denisborovkov.librarymanager2.model.Book;
import org.denisborovkov.librarymanager2.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Year;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTests {
    @Mock BookRepository books;
    private BookService service;

    @BeforeEach
    void setUp() {
        var metadataMapper = new MetadataMapperImpl();
        service = new BookService(books, new BookMapperImpl(metadataMapper), metadataMapper);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3})
    void createsRequestedCopiesAndMaintainsBidirectionalReferences(int quantity) {
        UUID id = UUID.randomUUID();
        when(books.save(any(Book.class))).thenAnswer(invocation -> {
            Book book = invocation.getArgument(0);
            assertThat(book.getBookCopies()).hasSize(quantity).allSatisfy(copy -> {
                assertThat(copy.getBook()).isSameAs(book);
                assertThat(copy.getBookStatus()).isEqualTo(BookStatus.AVAILABLE);
            });
            assertThat(book.getBookMetadata().getBook()).isSameAs(book);
            assertThat(book.getBookMetadata().getPublicationYear()).isEqualTo(Year.of(2000));
            assertThat(book.getBookMetadata().getPageCount()).isEqualTo(123);
            book.setId(id);
            return book;
        });
        assertThat(service.createBook(request(quantity)).id()).isEqualTo(id);
    }

    @Test
    void negativeQuantityIsRejectedBeforePersistence() {
        assertThatThrownBy(() -> service.createBook(request(-1)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(books);
    }

    @ParameterizedTest
    @ValueSource(strings = {"read", "update", "metadata", "delete"})
    void missingBookOperationsThrowDomainException(String operation) {
        UUID id = UUID.randomUUID();
        when(books.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> {
            switch (operation) {
                case "read" -> service.getBookDtoById(id);
                case "update" -> service.updateBook(new UpdateBookRequest(id, "Title", "Author"));
                case "metadata" -> service.updateBookMetadata(new UpdateMetadataRequest(id, null, null, 100));
                case "delete" -> service.deleteBook(id);
                default -> throw new AssertionError(operation);
            }
        }).isInstanceOf(BookNotFoundException.class);
        verify(books, never()).deleteById(any());
        verify(books, never()).save(any());
    }

    @Test
    void updatingBookPreservesIdentityMetadataAndCopies() {
        var mapper = new BookMapperImpl(new MetadataMapperImpl());
        Book book = mapper.toEntity(request(1));
        book.setId(UUID.randomUUID());
        book.addCopy(new org.denisborovkov.librarymanager2.model.BookCopy());
        var metadata = book.getBookMetadata();
        var copy = book.getBookCopies().getFirst();
        when(books.findById(book.getId())).thenReturn(Optional.of(book));
        var result = service.updateBook(new UpdateBookRequest(book.getId(), "New title", "New author"));
        assertThat(result.bookDTO()).isEqualTo(new BookDTO(book.getId(), "New title", "New author"));
        assertThat(book.getBookMetadata()).isSameAs(metadata);
        assertThat(book.getBookCopies()).containsExactly(copy);
    }

    private CreateBookRequest request(int quantity) {
        return new CreateBookRequest("Title", "Author", quantity, "isbn", Year.of(2000), 123);
    }
}
