package org.denisborovkov.librarymanager2.exception;

public class ReservationIsAlreadyExpiredException extends RuntimeException {
    public ReservationIsAlreadyExpiredException() {
        super("Reservation is already expired");
    }
}
