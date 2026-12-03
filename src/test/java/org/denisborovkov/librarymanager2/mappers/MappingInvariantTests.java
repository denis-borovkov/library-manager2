package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataRequest;
import org.denisborovkov.librarymanager2.dto.user.UpdateUserRequest;
import org.denisborovkov.librarymanager2.enums.UserStatus;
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
        Book book = bookMapper.toEntity(new CreateBookRequest("Old", "Author", 0, "isbn", Year.of(2000), 123));
        UUID originalId = UUID.randomUUID();
        book.setId(originalId);
        book.setCategory("Category");
        book.addCopy(new BookCopy());
        var metadata = book.getBookMetadata();
        var copy = book.getBookCopies().getFirst();
        bookMapper.updateEntityFromDto(new UpdateBookRequest(UUID.randomUUID(), "New", "New author"), book);
        assertThat(book.getId()).isEqualTo(originalId);
        assertThat(book.getCategory()).isEqualTo("Category");
        assertThat(book.getBookMetadata()).isSameAs(metadata);
        assertThat(metadata.getBook()).isSameAs(book);
        assertThat(book.getBookCopies()).containsExactly(copy);
        assertThat(copy.getBook()).isSameAs(book);
        assertThat(bookMapper.toBookDto(book)).isEqualTo(new BookDTO(originalId, "New", "New author"));
    }

    @Test
    void metadataPatchPreservesIdentityOwnershipAndOmittedValues() {
        Book owner = new Book();
        BookMetadata metadata = BookMetadata.builder().id(42L).isbn("isbn")
                .publicationYear(Year.of(2000)).pageCount(123).build();
        owner.setBookMetadata(metadata);
        metadataMapper.updateMetadata(new UpdateMetadataRequest(UUID.randomUUID(), null, null, 0), metadata);
        assertThat(metadata.getId()).isEqualTo(42L);
        assertThat(metadata.getBook()).isSameAs(owner);
        assertThat(metadata.getIsbn()).isEqualTo("isbn");
        assertThat(metadata.getPublicationYear()).isEqualTo(Year.of(2000));
        assertThat(metadata.getPageCount()).isZero();
    }

    @Test
    void userUpdateCannotOverwritePersistenceIdentity() {
        User user = new User();
        user.setId(1L);
        user.setEmail("old@example.com");
        user.setUserStatus(UserStatus.ACTIVE);
        new UserMapperImpl().updateEntity(
                new UpdateUserRequest(99L, "New", "password", "Reader", "Name", "new@example.com", UserStatus.INACTIVE),
                user
        );
        assertThat(user.getId()).isEqualTo(1L);
        assertThat(user.getUserStatus()).isEqualTo(UserStatus.INACTIVE);
        assertThat(user.getEmail()).isEqualTo("new@example.com");
    }
}
