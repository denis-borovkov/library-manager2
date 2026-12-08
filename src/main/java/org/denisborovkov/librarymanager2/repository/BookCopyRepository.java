package org.denisborovkov.librarymanager2.repository;

import jakarta.persistence.LockModeType;
import org.denisborovkov.librarymanager2.enums.BookCopyStatus;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BookCopy> findFirstByBookIdAndBookCopyStatus(
            UUID bookId,
            BookCopyStatus bookCopyStatus
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
             SELECT bc FROM BookCopy bc WHERE bc.id = :id
            """)
    Optional<BookCopy> findByIdForUpdate(Long id);
}
