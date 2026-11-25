package org.denisborovkov.librarymanager2.exception;

public class UserNotFoundException extends ResourceNotFoundException {
    public UserNotFoundException() {
        super("user.not.found");
    }
}
