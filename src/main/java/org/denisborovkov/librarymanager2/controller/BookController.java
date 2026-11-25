package org.denisborovkov.librarymanager2.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataResponse;
import org.denisborovkov.librarymanager2.dto.metadata.UpdateMetadataRequest;
import org.denisborovkov.librarymanager2.service.BookService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
@Validated
public class BookController {

    private final BookService bookService;

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateBookResponse createBookResponse(
            @RequestBody @Valid CreateBookRequest request) {
        return bookService.createBook(request);
    }

    @GetMapping("/{id}")
    public BookDTO getBookDto(@PathVariable UUID id) {
        return bookService.getBookDtoById(id);
    }

    @GetMapping
    public PagedModel<BookDTO> getBookPage(Pageable pageable) {
        Page<BookDTO> page = bookService.getBooksPage(pageable);
        return new PagedModel<>(page);
    }

    @PatchMapping("/update")
    public UpdateBookResponse updateBookResponse(
            @RequestBody @Valid UpdateBookRequest request) {
        return bookService.updateBook(request);
    }

    @PatchMapping("/metadata/update")
    public UpdateMetadataResponse updateBookMetadata(
            @RequestBody @Valid UpdateMetadataRequest request) {
        return bookService.updateBookMetadata(request);
    }

    @DeleteMapping("/delete/{uuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBook(@PathVariable UUID uuid) {
        bookService.deleteBook(uuid);
    }
}
