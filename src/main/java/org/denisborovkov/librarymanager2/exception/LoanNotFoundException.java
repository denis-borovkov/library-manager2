package org.denisborovkov.librarymanager2.exception;

public class LoanNotFoundException extends ResourceNotFoundException {
    public LoanNotFoundException() {
        super("loan.not.found");
    }
}
