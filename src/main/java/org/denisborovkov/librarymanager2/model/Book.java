package org.denisborovkov.librarymanager2.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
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
