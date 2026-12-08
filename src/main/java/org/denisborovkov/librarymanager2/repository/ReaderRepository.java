package org.denisborovkov.librarymanager2.repository;

import org.denisborovkov.librarymanager2.model.Reader;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReaderRepository extends JpaRepository<Reader, UUID> {
}
