package org.denisborovkov.librarymanager2.handler;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.exception.*;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.security.sasl.AuthenticationException;
import java.util.Locale;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthenticationException(
            AuthenticationException exception,
            Locale locale) {

        return buildProblem(
                HttpStatus.UNAUTHORIZED,
                exception.getMessage(),
                locale);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(
            ResourceNotFoundException exception,
            Locale locale
    ) {
        return buildProblem(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                locale
        );
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail handleBadRequest(
            BadRequestException exception,
            Locale locale) {
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                locale
        );
    }

    private ProblemDetail buildProblem(
            HttpStatus status,
            String messageKey,
            Locale locale) {

        ProblemDetail problem = ProblemDetail.forStatus(status);

        problem.setTitle(messageSource.getMessage(
                messageKey + ".title", null, locale));

        problem.setDetail(messageSource.getMessage(
                messageKey + ".detail", null, locale));

        return problem;
    }
}
