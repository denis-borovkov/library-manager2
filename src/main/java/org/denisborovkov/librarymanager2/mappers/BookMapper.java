package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.book.BookDTO;
import org.denisborovkov.librarymanager2.dto.book.CreateBookRequest;
import org.denisborovkov.librarymanager2.dto.book.UpdateBookRequest;
import org.denisborovkov.librarymanager2.model.Book;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(config = MappingConfig.class, uses = MetadataMapper.class)
public interface BookMapper {

    BookDTO toDto(Book book);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "author", source = "author")
    @Mapping(target = "bookMetadata", source = "request")
    Book toEntity(CreateBookRequest request);

    @BeanMapping(
            ignoreByDefault = true,
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
    )
    @Mapping(target = "title", source = "title")
    @Mapping(target = "author", source = "author")
    void updateEntity(UpdateBookRequest request, @MappingTarget Book book);
}
