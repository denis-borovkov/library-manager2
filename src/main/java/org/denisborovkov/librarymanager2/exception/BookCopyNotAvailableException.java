package org.denisborovkov.librarymanager2.exception;

public class BookCopyNotAvailableException extends ResourceNotFoundException {
    public BookCopyNotAvailableException() {
        super("book.copy.unavailable");
    }
}
