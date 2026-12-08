package org.denisborovkov.librarymanager2.model;

import jakarta.persistence.*;
import lombok.*;
import org.denisborovkov.librarymanager2.enums.BookCopyStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private String author;

    private String category;

    @Setter(AccessLevel.NONE)
    @OneToMany(
            mappedBy = "book",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<BookCopy> bookCopies = new ArrayList<>();

    @OneToOne(
            mappedBy = "book",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private BookMetadata bookMetadata;

    public int getTotalBookCopies() {
        return bookCopies.size();
    }

    public long getAvailableBookCopies() {
        return bookCopies.stream()
                .filter(bookCopy ->
                        bookCopy.getBookCopyStatus() == BookCopyStatus.AVAILABLE)
                .count();
    }

    public void setBookMetadata(BookMetadata metadata) {
        this.bookMetadata = metadata;
        if (metadata != null) {
            metadata.setBook(this);
        }
    }

    public void addCopy(BookCopy copy) {
        bookCopies.add(copy);
        copy.setBook(this);
    }
}
