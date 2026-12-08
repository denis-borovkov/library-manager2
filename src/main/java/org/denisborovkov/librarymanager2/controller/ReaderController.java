package org.denisborovkov.librarymanager2.controller;

import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.reader.CreateReaderRequest;
import org.denisborovkov.librarymanager2.dto.reader.UpdateReaderRequest;
import org.denisborovkov.librarymanager2.dto.reader.ReaderDTO;
import org.denisborovkov.librarymanager2.service.ReaderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/readers")
@RequiredArgsConstructor
@Validated
public class ReaderController {

    private final ReaderService readerService;

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public ReaderDTO createReader(@Valid @RequestBody CreateReaderRequest request) {
        return readerService.createReader(request);
    }

    @GetMapping("/reader/{id}")
    public ReaderDTO getReader(@PathVariable UUID id) {
        return readerService.getReaderById(id);
    }

    @GetMapping()
    public PagedModel<ReaderDTO> getReaderPage(Pageable pageable) {
        Page<ReaderDTO> page = readerService.getReaders(pageable);
        return new PagedModel<>(page);
    }

    @PatchMapping("/update")
    public ReaderDTO updateReader(@Valid @RequestBody UpdateReaderRequest request) {
        return readerService.updateReader(request);
    }

    @DeleteMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReader(UUID id) {
        readerService.deleteReaderById(id);
    }
}
