package org.denisborovkov.librarymanager2.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.user.CreateUserRequest;
import org.denisborovkov.librarymanager2.dto.user.UpdateUserRequest;
import org.denisborovkov.librarymanager2.dto.user.UserDTO;
import org.denisborovkov.librarymanager2.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDTO createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @GetMapping("/user/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @GetMapping()
    public PagedModel<UserDTO> getUserPage(Pageable pageable) {
        Page<UserDTO> page = userService.getUsers(pageable);
        return new PagedModel<>(page);
    }

    @PatchMapping("/update")
    public UserDTO updateUser(@Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(request);
    }

    @DeleteMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(Long id) {
        userService.deleteUserById(id);
    }
}
