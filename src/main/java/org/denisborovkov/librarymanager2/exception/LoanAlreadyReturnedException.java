package org.denisborovkov.librarymanager2.exception;

public class LoanAlreadyReturnedException extends BadRequestException {
    public LoanAlreadyReturnedException(String message) {
        super(message);
    }
}
