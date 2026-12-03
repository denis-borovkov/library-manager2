package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.denisborovkov.librarymanager2.dto.user.CreateUserRequest;
import org.denisborovkov.librarymanager2.dto.user.UserDTO;
import org.denisborovkov.librarymanager2.dto.user.UpdateUserRequest;
import org.denisborovkov.librarymanager2.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(config = MappingConfig.class)
public interface UserMapper {

    UserDTO toUserDTO(User user);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userStatus", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "password", ignore = true)
    User toUserEntity(CreateUserRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "userStatus", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(UpdateUserRequest request, @MappingTarget User user);
}
