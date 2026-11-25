package org.denisborovkov.librarymanager2.exception;

public abstract class ResourceNotFoundException extends RuntimeException {
    protected ResourceNotFoundException(String messageKey) {
        super(messageKey);
    }
}
