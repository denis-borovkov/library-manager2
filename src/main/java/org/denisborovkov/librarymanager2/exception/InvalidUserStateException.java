package org.denisborovkov.librarymanager2.exception;

public class InvalidUserStateException extends BadRequestException {
    public InvalidUserStateException(String message) {
        super(message);
    }
}
