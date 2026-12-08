package org.denisborovkov.librarymanager2.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.metadata.BookMetadataDTO;
import org.denisborovkov.librarymanager2.service.BookService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/metadata")
@RequiredArgsConstructor
public class MetadataController {

    private final BookService bookService;

    @PatchMapping("/metadata/{id}")
    public BookMetadataDTO updateBookMetadata(@PathVariable UUID id,
                                              @RequestBody @Valid BookMetadataDTO request) {
        return bookService.updateBookMetadata(id, request);
    }
}
