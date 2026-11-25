package org.denisborovkov.librarymanager2.exception;

public class BookNotFoundException extends ResourceNotFoundException {
    public BookNotFoundException() {
        super("book.not.found");
    }
}
