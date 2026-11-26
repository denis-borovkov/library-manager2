package org.denisborovkov.librarymanager2.exception;

public class ReservationNotFoundException extends RuntimeException {
    public ReservationNotFoundException() {
        super("Book reservation not found!");
    }
}
