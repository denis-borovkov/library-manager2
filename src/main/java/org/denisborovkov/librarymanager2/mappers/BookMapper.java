package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.book.*;
import org.denisborovkov.librarymanager2.model.Book;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(config = MappingConfig.class, uses = MetadataMapper.class)
public interface BookMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "bookCopies", ignore = true)
    @Mapping(target = "bookMetadata", source = "request")
    Book toEntity(CreateBookRequest request);

    BookDTO toBookDto(Book book);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "bookCopies", ignore = true)
    @Mapping(target = "bookMetadata", ignore = true)
    void updateEntityFromDto(UpdateBookRequest request, @MappingTarget Book book);

    @Mapping(target = "bookDTO", source = "book")
    UpdateBookResponse toUpdateBookResponse(Book book);

    CreateBookResponse toCreateBookResponse(Book book);
}
