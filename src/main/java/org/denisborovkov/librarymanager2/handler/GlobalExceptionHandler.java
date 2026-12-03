package org.denisborovkov.librarymanager2.handler;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.exception.*;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.security.core.AuthenticationException;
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
                "error.unauthorized",
                "authentication.failed",
                locale);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(
            ResourceNotFoundException exception,
            Locale locale
    ) {
        return buildProblem(
                HttpStatus.NOT_FOUND,
                "error.not.found",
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
                "error.bad.request",
                exception.getMessage(),
                locale
        );
    }

    private ProblemDetail buildProblem(
            HttpStatus status,
            String titleKey,
            String detailKey,
            Locale locale) {

        ProblemDetail problem = ProblemDetail.forStatus(status);

        problem.setTitle(messageSource.getMessage(
                titleKey, null, locale));

        problem.setDetail(messageSource.getMessage(
                detailKey, null, locale));

        return problem;
    }
}
