package com.tcs.bank.customer.web;

import com.tcs.bank.customer.domain.exception.CustomerNotFoundException;
import com.tcs.bank.customer.domain.exception.DuplicateIdentificationException;
import com.tcs.bank.customer.domain.exception.InvalidCustomerDataException;
import com.tcs.bank.customer.domain.exception.InvalidCustomerPasswordException;
import jakarta.validation.ConstraintViolationException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.List;
import java.util.Locale;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCustomerNotFound(CustomerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.code(), exception.getMessage());
    }

    @ExceptionHandler(DuplicateIdentificationException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateIdentification(DuplicateIdentificationException exception) {
        return problem(HttpStatus.CONFLICT, exception.code(), exception.getMessage());
    }

    @ExceptionHandler(InvalidCustomerDataException.class)
    public ResponseEntity<ProblemDetail> handleInvalidCustomerData(InvalidCustomerDataException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.code(), exception.getMessage());
    }

    @ExceptionHandler(InvalidCustomerPasswordException.class)
    public ResponseEntity<ProblemDetail> handleInvalidCustomerPassword(InvalidCustomerPasswordException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.code(), exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception) {
        var response = createProblem(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "One or more request fields are invalid."
        );
        List<ValidationViolation> violations = exception.getBindingResult().getFieldErrors().stream()
                .map(this::toViolation)
                .toList();
        response.setProperty("violations", violations);
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler({ConstraintViolationException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> handleInvalidRequestParameter(Exception exception) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_PARAMETER", "A request parameter is invalid.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "The request body is invalid.");
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ProblemDetail> handleConcurrentModification(Exception exception) {
        return problem(
                HttpStatus.CONFLICT,
                "CONCURRENT_MODIFICATION",
                "The resource was modified by another request. Retry with the latest representation."
        );
    }

    private ValidationViolation toViolation(FieldError fieldError) {
        return new ValidationViolation(fieldError.getField(), fieldError.getDefaultMessage());
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String detail) {
        return ResponseEntity.status(status).body(createProblem(status, code, detail));
    }

    private ProblemDetail createProblem(HttpStatus status, String code, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setType(URI.create("urn:bank:problem:" + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        problem.setProperty("code", code);
        return problem;
    }

    private record ValidationViolation(String field, String message) {
    }
}
