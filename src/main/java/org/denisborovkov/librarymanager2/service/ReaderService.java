package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.dto.reader.CreateReaderRequest;
import org.denisborovkov.librarymanager2.dto.reader.ReaderDTO;
import org.denisborovkov.librarymanager2.dto.reader.UpdateReaderRequest;
import org.denisborovkov.librarymanager2.enums.ReaderStatus;
import org.denisborovkov.librarymanager2.exception.ReaderNotFoundException;
import org.denisborovkov.librarymanager2.mappers.ReaderMapper;
import org.denisborovkov.librarymanager2.model.Reader;
import org.denisborovkov.librarymanager2.repository.ReaderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReaderService {

    private final ReaderRepository readerRepository;
    private final ReaderMapper readerMapper;

    @Transactional
    public ReaderDTO createReader(CreateReaderRequest request) {
        log.debug("Creating reader");

        Reader reader = readerMapper.toEntity(request);

        log.info("Reader saved: readerId={}", reader.getId());

        return readerMapper.toDto(reader);
    }

    @Transactional(readOnly = true)
    public ReaderDTO getReaderById(UUID id) {
        log.debug("Fetching reader: readerId={}", id);

        Reader reader = readerRepository.findById(id).orElseThrow(() -> {
            log.warn("Reader not found: readerId={}", id);
            return new ReaderNotFoundException();
        });

        return readerMapper.toDto(reader);
    }

    @Transactional(readOnly = true)
    public Page<ReaderDTO> getReaders(Pageable pageable) {
        log.debug("Fetching readers: pageable={}", pageable);

        return readerRepository.findAll(pageable).map(readerMapper::toDto);
    }

    @Transactional
    public ReaderDTO updateReader(UpdateReaderRequest request) {
        log.debug("Updating reader: readerId={}", request.id());

        Reader reader = readerRepository.findById(request.id()).orElseThrow(() -> {
            log.warn("Reader for update not found: readerId={}", request.id());
            return new ReaderNotFoundException();
        });

        readerMapper.updateEntity(request, reader);
        log.info("Reader updated: readerId={}, status={}", reader.getId(), reader.getUserAccount().getReaderStatus());

        return readerMapper.toDto(reader);
    }

    @Transactional
    public void changeReaderStatus(UUID id, ReaderStatus readerStatus) {
        Reader reader = readerRepository.findById(id).orElseThrow(ReaderNotFoundException::new);
        reader.getUserAccount().setReaderStatus(readerStatus);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteReaderById(UUID id) {
        log.debug("Deleting reader: readerId={}", id);

        Reader reader = readerRepository.findById(id).orElseThrow(() -> {
            log.warn("Reader not found for deletion: readerId={}", id);
            return new ReaderNotFoundException();
        });
        reader.getUserAccount().setReaderStatus(ReaderStatus.DELETED);

        log.info("Reader marked as deleted: readerId={}", id);
    }
}
