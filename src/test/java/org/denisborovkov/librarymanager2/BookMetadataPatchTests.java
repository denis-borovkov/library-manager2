package org.denisborovkov.librarymanager2;

import jakarta.persistence.EntityManager;
import org.denisborovkov.librarymanager2.dto.book.CreateBookRequest;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataRequest;
import org.denisborovkov.librarymanager2.enums.BookStatus;
import org.denisborovkov.librarymanager2.model.Book;
import org.denisborovkov.librarymanager2.model.BookMetadata;
import org.denisborovkov.librarymanager2.repository.BookRepository;
import org.denisborovkov.librarymanager2.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:librarymanager-tests;DB_CLOSE_DELAY=-1")
@Transactional
class BookMetadataPatchTests {
    @Autowired private BookService bookService;
    @Autowired private BookRepository bookRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void creationPersistsMetadataAndCopiesWithTheirBookReferences() {
        UUID publicId = createBook();
        Book book = reload(publicId);
        assertThat(book.getBookMetadata().getBook()).isSameAs(book);
        assertThat(book.getBookMetadata().getPageCount()).isEqualTo(200);
        assertThat(book.getBookCopies()).hasSize(3).allSatisfy(copy -> {
            assertThat(copy.getBook()).isSameAs(book);
            assertThat(copy.getBookStatus()).isEqualTo(BookStatus.AVAILABLE);
        });
    }

    @Test
    void isbnOnlyPatchPreservesOtherFieldsAndCopies() {
        UUID publicId = createBook();
        var response = bookService.updateBookMetadata(
                new UpdateMetadataRequest(publicId, "new-isbn", null, null));
        Book book = reload(publicId);
        BookMetadata metadata = book.getBookMetadata();
        assertThat(metadata.getIsbn()).isEqualTo("new-isbn");
        assertThat(metadata.getPublicationYear()).isEqualTo(Year.of(2000));
        assertThat(metadata.getPageCount()).isEqualTo(200);
        assertThat(book.getBookCopies()).hasSize(3);
        assertThat(response.isbn()).isEqualTo(metadata.getIsbn());
        assertThat(response.publicationYear()).isEqualTo(metadata.getPublicationYear());
        assertThat(response.pageCount()).isEqualTo(metadata.getPageCount());
    }

    @Test
    void patchAppliesPublicationYearAndZeroPageCount() {
        UUID publicId = createBook();
        bookService.updateBookMetadata(new UpdateMetadataRequest(publicId, null, Year.of(2020), 0));
        BookMetadata metadata = reload(publicId).getBookMetadata();
        assertThat(metadata.getIsbn()).isEqualTo("original-isbn");
        assertThat(metadata.getPublicationYear()).isEqualTo(Year.of(2020));
        assertThat(metadata.getPageCount()).isZero();
    }

    @Test
    void patchCreatesMetadataForBookWithoutMetadata() {
        Book book = new Book();
        book.setTitle("Without metadata");
        book.setAuthor("Author");
        bookRepository.saveAndFlush(book);
        UUID publicId = book.getId();
        entityManager.clear();
        bookService.updateBookMetadata(new UpdateMetadataRequest(publicId, "added-isbn", null, 100));
        Book reloaded = reload(publicId);
        assertThat(reloaded.getBookMetadata().getIsbn()).isEqualTo("added-isbn");
        assertThat(reloaded.getBookMetadata().getBook()).isSameAs(reloaded);
    }

    private UUID createBook() {
        return bookService.createBook(new CreateBookRequest(
                "Test book", "Test author", 3, "original-isbn", Year.of(2000), 200)).id();
    }

    private Book reload(UUID publicId) {
        entityManager.flush();
        entityManager.clear();
        return bookRepository.findById(publicId).orElseThrow();
    }
}
