package org.denisborovkov.librarymanager2.exception;

public class InvalidReservationStatusException extends RuntimeException {
    public InvalidReservationStatusException() {
        super("Invalid reservation state");
    }
}
