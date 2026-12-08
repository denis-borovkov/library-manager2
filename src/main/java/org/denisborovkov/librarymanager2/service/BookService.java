package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.dto.metadata.BookMetadataDTO;
import org.denisborovkov.librarymanager2.exception.BookNotFoundException;
import org.denisborovkov.librarymanager2.mappers.BookMapper;
import org.denisborovkov.librarymanager2.mappers.MetadataMapper;
import org.denisborovkov.librarymanager2.model.Book;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.BookMetadata;
import org.denisborovkov.librarymanager2.repository.BookRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookService {

    private final BookRepository bookRepository;
    private final BookMapper bookMapper;
    private final MetadataMapper metadataMapper;

    @Transactional
    public BookDTO createBook(CreateBookRequest request) {
        log.debug("Creating book: quantity={}", request.quantity());

        Book book = bookMapper.toEntity(request);
        createCopies(book, request.quantity());
        Book savedBook = bookRepository.save(book);

        log.info("Book saved: uuid={}, quantity={}",
                savedBook.getId(), request.quantity()
        );
        return bookMapper.toDto(savedBook);
    }

    @Transactional(readOnly = true)
    public BookDTO getBookDtoById(UUID uuid) {
        log.debug("Fetching book: uuid={}", uuid);

        Book book = bookRepository.findById(uuid).orElseThrow(() -> {
            log.warn("Book not found: uuid={}", uuid);
            return new BookNotFoundException();
        });

        return bookMapper.toDto(book);
    }

    @Transactional(readOnly = true)
    public Page<BookDTO> getBooksPage(Pageable pageable) {
        log.debug("Fetching books: pageable={}", pageable);
        return bookRepository.findAll(pageable).map(bookMapper::toDto);
    }

    @Transactional
    public BookDTO updateBook(UUID id, UpdateBookRequest request) {
        log.debug("Updating book: id={}", id);

        Book book = bookRepository.findById(id).orElseThrow(() -> {
            log.warn("Book not found for update: id={}", id);
            return new BookNotFoundException();
        });

        bookMapper.updateEntity(request, book);

        log.info("Book updated: uuid={}", book.getId());

        return bookMapper.toDto(book);
    }

    @Transactional
    public BookMetadataDTO updateBookMetadata(UUID id, BookMetadataDTO request) {
        log.debug("Updating book metadata: uuid={}", id);

        Book book = bookRepository.findById(id).orElseThrow(() -> {
            log.warn("Book not found for metadata update: uuid={}", id);
            return new BookNotFoundException();
        });

        BookMetadata metadata = book.getBookMetadata();

        if (metadata == null) {
            metadata = new BookMetadata();
            book.setBookMetadata(metadata);
        }

        metadataMapper.updateEntity(request, metadata);
        log.info("Book metadata updated: uuid={}", book.getId());
        return metadataMapper.toDto(metadata);
    }

    @Transactional
    public void deleteBook(UUID uuid) {
        log.debug("Deleting book: uuid={}", uuid);

        Book book = bookRepository.findById(uuid).orElseThrow(() -> {
            log.warn("Book not found for deletion: uuid={}", uuid);
            return new BookNotFoundException();
        });

        bookRepository.deleteById(book.getId());
        log.info("Book deleted: uuid={}", uuid);
    }

    private void createCopies(Book book, int quantity) {
        if (quantity < 0) {
            log.warn("Book copy creation rejected: quantity={}", quantity);
            throw new IllegalArgumentException(
                    "Quantity cannot be negative");
        }

        for (int i = 0; i < quantity; i++) {
            book.addCopy(new BookCopy());
        }
    }
}
