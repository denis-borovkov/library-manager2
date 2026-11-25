package org.denisborovkov.librarymanager2.exception;

public class BookCopyAlreadyReservedException extends RuntimeException {
    public BookCopyAlreadyReservedException() {
        super("Book already reserved");
    }
}
