package com.myda.ledger.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateDocumentException.class)
    public ProblemDetail handleDuplicateDocumentException(DuplicateDocumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                ex.getMessage()
        );
        problem.setTitle("Document Conflict");
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        if (isUniqueConstraintViolation(ex)) {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.CONFLICT,
                    "A document with this external reference already exists."
            );
            problem.setTitle("Document Conflict");
            return problem;
        }

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected database integrity error occurred."
        );
        problem.setTitle("Database Error");
        return problem;
    }

    private boolean isUniqueConstraintViolation(DataIntegrityViolationException ex) {
        Throwable rootCause = ex.getRootCause();
        String message = (rootCause != null && rootCause.getMessage() != null)
                ? rootCause.getMessage().toLowerCase()
                : (ex.getMessage() != null ? ex.getMessage().toLowerCase() : "");

        if (message.contains("unique") || message.contains("duplicate") || message.contains("23505")) {
            return true;
        }

        Throwable current = ex;
        while (current != null) {
            if (current instanceof SQLException sqlEx) {
                if ("23505".equals(sqlEx.getSQLState())) {
                    return true;
                }
            }
            current = current.getCause();
        }

        return false;
    }
}
