package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.dto.metadata.BookMetadataDTO;
import org.denisborovkov.librarymanager2.dto.reader.UpdateReaderRequest;
import org.denisborovkov.librarymanager2.enums.ReaderStatus;
import org.denisborovkov.librarymanager2.model.*;
import org.junit.jupiter.api.Test;

import java.time.Year;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MappingInvariantTests {
    private final MetadataMapper metadataMapper = new MetadataMapperImpl();
    private final BookMapper bookMapper = new BookMapperImpl(metadataMapper);

    @Test
    void bookUpdateCannotReplaceIdentityOrRelationships() {
        Book book = bookMapper.toEntity(new CreateBookRequest("Old", "Author", 0, "ISBN", Year.of(2000), 123));
        UUID originalId = UUID.randomUUID();
        book.setId(originalId);
        book.setCategory("Category");
        book.addCopy(new BookCopy());
        var metadata = book.getBookMetadata();
        var copy = book.getBookCopies().getFirst();
        bookMapper.updateEntity(new UpdateBookRequest("New", "New author"), book);
        assertThat(book.getId()).isEqualTo(originalId);
        assertThat(book.getCategory()).isEqualTo("Category");
        assertThat(book.getBookMetadata()).isSameAs(metadata);
        assertThat(metadata.getBook()).isSameAs(book);
        assertThat(book.getBookCopies()).containsExactly(copy);
        assertThat(copy.getBook()).isSameAs(book);
        assertThat(bookMapper.toDto(book)).isEqualTo(new BookDTO(originalId, "New", "New author", book.getTotalBookCopies(), book.getAvailableBookCopies()));
    }

    @Test
    void metadataPatchPreservesIdentityOwnershipAndOmittedValues() {
        Book owner = new Book();
        BookMetadata metadata = new BookMetadata();
        UUID metadataId = UUID.randomUUID();
        metadata.setId(metadataId);
        metadata.setIsbn("ISBN");
        metadata.setPublicationYear(Year.of(2000));
        metadata.setPageCount(123);
        owner.setBookMetadata(metadata);
        metadataMapper.updateEntity(new BookMetadataDTO(null, null, 0), metadata);
        assertThat(metadata.getId()).isEqualTo(metadataId);
        assertThat(metadata.getBook()).isSameAs(owner);
        assertThat(metadata.getIsbn()).isEqualTo("ISBN");
        assertThat(metadata.getPublicationYear()).isEqualTo(Year.of(2000));
        assertThat(metadata.getPageCount()).isZero();
    }

    @Test
    void readerUpdateCannotOverwritePersistenceIdentity() {
        Reader reader = new Reader();
        UUID id = UUID.randomUUID();
        reader.setId(id);
        reader.setEmail("old@example.com");
        reader.getUserAccount().setReaderStatus(ReaderStatus.ACTIVE);
        new ReaderMapperImpl().updateEntity(
                new UpdateReaderRequest(UUID.randomUUID(), "New", "password", "Reader", "Name", "new@example.com", ReaderStatus.INACTIVE),
                reader
        );
        assertThat(reader.getId()).isEqualTo(id);
        assertThat(reader.getUserAccount().getReaderStatus()).isEqualTo(ReaderStatus.ACTIVE);
        assertThat(reader.getFirstName()).isEqualTo("Reader");
        assertThat(reader.getEmail()).isEqualTo("new@example.com");
    }
}
