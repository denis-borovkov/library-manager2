package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataRequest;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataResponse;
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
    public CreateBookResponse createBook(CreateBookRequest request) {
        log.debug("Creating book: quantity={}", request.quantity());

        Book book = bookMapper.toEntity(request);
        createCopies(book, request.quantity());
        Book savedBook = bookRepository.save(book);

        log.info("Book saved: publicId={}, quantity={}",
                savedBook.getId(), request.quantity()
        );
        return bookMapper.toCreateBookResponse(savedBook);
    }

    @Transactional(readOnly = true)
    public BookDTO getBookDtoById(UUID uuid) {
        log.debug("Fetching book: uuid={}", uuid);

        Book book = bookRepository.findById(uuid).orElseThrow(() -> {
            log.warn("Book not found: uuid={}", uuid);
            return new BookNotFoundException();
        });

        return bookMapper.toBookDto(book);
    }

    @Transactional(readOnly = true)
    public Page<BookDTO> getBooksPage(Pageable pageable) {
        log.debug("Fetching books: pageable={}", pageable);
        return bookRepository.findAll(pageable).map(bookMapper::toBookDto);
    }

    @Transactional
    public UpdateBookResponse updateBook(UpdateBookRequest request) {
        log.debug("Updating book: id={}", request.id());

        Book book = bookRepository.findById(request.id()).orElseThrow(() -> {
            log.warn("Book not found for update: id={}", request.id());
            return new BookNotFoundException();
        });

        bookMapper.updateEntityFromDto(request, book);

        log.info("Book updated: publicId={}", book.getId());

        return bookMapper.toUpdateBookResponse(book);
    }

    @Transactional
    public UpdateMetadataResponse updateBookMetadata(UpdateMetadataRequest request) {
        log.debug("Updating book metadata: publicId={}", request.publicId());

        Book book = bookRepository.findById(request.publicId()).orElseThrow(() -> {
            log.warn("Book not found for metadata update: publicId={}", request.publicId());
            return new BookNotFoundException();
        });

        BookMetadata metadata = book.getBookMetadata();

        if (metadata == null) {
            metadata = new BookMetadata();
            book.setBookMetadata(metadata);
        }

        metadataMapper.updateMetadata(request, metadata);
        log.info("Book metadata updated: publicId={}", book.getId());
        return metadataMapper.toUpdateMetadataResponse(metadata);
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
            log.warn("Book creation rejected: quantity={}", quantity);
            throw new IllegalArgumentException(
                    "Quantity cannot be negative");
        }

        for (int i = 0; i < quantity; i++) {
            book.addCopy(new BookCopy());
        }
    }
}
