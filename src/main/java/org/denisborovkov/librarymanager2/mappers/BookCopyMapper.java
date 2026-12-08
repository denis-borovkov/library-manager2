package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.bookcopy.BookCopyDTO;
import org.denisborovkov.librarymanager2.model.BookCopy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MappingConfig.class, uses = BookMapper.class)
public interface BookCopyMapper {

    @Mapping(target = "bookDTO", source = "book")
    BookCopyDTO toDto(BookCopy bookCopy);
}
