package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.loan.LoanDTO;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.Loan;
import org.denisborovkov.librarymanager2.model.Reader;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDateTime;

@Mapper(config = MappingConfig.class, uses = {BookCopyMapper.class, ReaderMapper.class})
public interface LoanMapper {

    @Mapping(target = "bookCopyDTO", source = "bookCopy")
    LoanDTO toDto(Loan loan);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "returnedAt", ignore = true)
    Loan toEntity(BookCopy bookCopy, Reader reader, LocalDateTime borrowedAt, LocalDateTime dueAt);
}
