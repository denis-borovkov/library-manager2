package org.denisborovkov.librarymanager2.exception;

public class InvalidReaderStateException extends BadRequestException {
    public InvalidReaderStateException() {
        super("reader.cannot.borrow");
    }
}
