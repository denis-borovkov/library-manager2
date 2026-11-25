package org.denisborovkov.librarymanager2.exception;

public class InvalidLoanPeriodException extends BadRequestException {
    public InvalidLoanPeriodException() {
        super("loan.invalid.period");
    }
}
