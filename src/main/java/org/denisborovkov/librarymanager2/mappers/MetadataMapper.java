package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.book.CreateBookRequest;
import org.denisborovkov.librarymanager2.dto.metadata.BookMetadataDTO;
import org.denisborovkov.librarymanager2.model.BookMetadata;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(config = MappingConfig.class)
public interface MetadataMapper {

    BookMetadataDTO toDto(BookMetadata metadata);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "book", ignore = true)
    BookMetadata toEntity(CreateBookRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "book", ignore = true)
    void updateEntity(BookMetadataDTO request, @MappingTarget BookMetadata metadata);
}
