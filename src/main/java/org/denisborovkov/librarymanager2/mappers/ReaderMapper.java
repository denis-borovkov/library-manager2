package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.reader.CreateReaderRequest;
import org.denisborovkov.librarymanager2.dto.reader.ReaderDTO;
import org.denisborovkov.librarymanager2.dto.reader.UpdateReaderRequest;
import org.denisborovkov.librarymanager2.model.Reader;
import org.mapstruct.*;

@Mapper(config = MappingConfig.class)
public interface ReaderMapper {

    ReaderDTO toDto(Reader reader);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "email", source = "email")
    Reader toEntity(CreateReaderRequest request);

    @BeanMapping(
            ignoreByDefault = true,
            nullValuePropertyMappingStrategy =
                    NullValuePropertyMappingStrategy.IGNORE
    )
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "email", source = "email")
    void updateEntity(
            UpdateReaderRequest request,
            @MappingTarget Reader reader
    );
}
