package org.denisborovkov.librarymanager2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Year;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "book_metadata")
public class BookMetadata {

    @Id
    private UUID id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id")
    private Book book;

    private String isbn;
    private Year publicationYear;
    private Integer pageCount;
}