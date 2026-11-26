package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.loan.LoanDTO;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.denisborovkov.librarymanager2.model.Loan;
import org.denisborovkov.librarymanager2.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDateTime;

@Mapper(config = MappingConfig.class, uses = {BookCopyMapper.class, UserMapper.class})
public interface LoanMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "returnedAt", ignore = true)
    @Mapping(target = "bookCopy", source = "bookCopy")
    @Mapping(target = "user", source = "user")
    @Mapping(target = "borrowedAt", source = "borrowedAt")
    @Mapping(target = "dueAt", source = "dueAt")
    Loan toEntity(BookCopy bookCopy, User user, LocalDateTime borrowedAt, LocalDateTime dueAt);

    @Mapping(target = "bookCopyDTO", source = "bookCopy")
    LoanDTO toDto(Loan loan);

}
