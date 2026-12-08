package org.denisborovkov.librarymanager2.exception;

public class ReaderNotFoundException extends ResourceNotFoundException {
    public ReaderNotFoundException() {
        super("reader.not.found");
    }
}
