package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.denisborovkov.librarymanager2.dto.user.CreateUserRequest;
import org.denisborovkov.librarymanager2.dto.user.UpdateUserRequest;
import org.denisborovkov.librarymanager2.dto.user.UserDTO;
import org.denisborovkov.librarymanager2.enums.UserStatus;
import org.denisborovkov.librarymanager2.exception.UserNotFoundException;
import org.denisborovkov.librarymanager2.mappers.UserMapper;
import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserDTO createUser(CreateUserRequest request) {
        log.debug("Creating user");

        User user = userMapper.toUserEntity(request);
        user.setPassword(passwordEncoder.encode(request.password()));
        User savedUser = userRepository.save(user);

        log.info("User saved: userId={}", savedUser.getId());

        return userMapper.toUserDTO(savedUser);
    }

    @Transactional(readOnly = true)
    public UserDTO getUserById(Long id) {
        log.debug("Fetching user: userId={}", id);

        User user = userRepository.getUserById(id).orElseThrow(() -> {
            log.warn("User not found: userId={}", id);
            return new UserNotFoundException();
        });

        return userMapper.toUserDTO(user);
    }

    @Transactional(readOnly = true)
    public Page<UserDTO> getUsers(Pageable pageable) {
        log.debug("Fetching users: pageable={}", pageable);

        return userRepository.findAll(pageable).map(userMapper::toUserDTO);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN') or (#request.username() == principal.username and #request.userStatus() == null)")
    public UserDTO updateUser(UpdateUserRequest request) {
        log.debug("Updating user: userId={}", request.id());

        User user = userRepository.getUserById(request.id()).orElseThrow(() -> {
            log.warn("User for update not found: userId={}", request.id());
            return new UserNotFoundException();
        });

        user.setPassword(passwordEncoder.encode(request.password()));
        userMapper.updateEntity(request, user);
        log.info("User updated: userId={}, status={}", user.getId(), user.getUserStatus());

        return userMapper.toUserDTO(user);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUserById(Long id) {
        log.debug("Deleting user: userId={}", id);

        User user = userRepository.getUserById(id).orElseThrow(() -> {
            log.warn("User not found for deletion: userId={}", id);
            return new UserNotFoundException();
        });
        user.setUserStatus(UserStatus.DELETED);

        log.info("User marked as deleted: userId={}", id);
    }
}
