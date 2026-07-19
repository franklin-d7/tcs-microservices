package com.tcs.bank.account.web;

import com.tcs.bank.account.domain.exception.AccountInactiveException;
import com.tcs.bank.account.domain.exception.AccountNotFoundException;
import com.tcs.bank.account.domain.exception.CustomerInactiveException;
import com.tcs.bank.account.domain.exception.CustomerProjectionNotReadyException;
import com.tcs.bank.account.domain.exception.DomainException;
import com.tcs.bank.account.domain.exception.DuplicateAccountNumberException;
import com.tcs.bank.account.domain.exception.InsufficientFundsException;
import com.tcs.bank.account.domain.exception.MovementAlreadyReversedException;
import com.tcs.bank.account.domain.exception.MovementNotFoundException;
import com.tcs.bank.account.domain.exception.OpeningMovementImmutableException;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.List;
import java.util.Locale;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomainException(DomainException exception) {
        if (exception instanceof CustomerProjectionNotReadyException) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .header(HttpHeaders.RETRY_AFTER, "1")
                    .body(createProblem(HttpStatus.SERVICE_UNAVAILABLE, exception.code(), exception.getMessage()));
        }
        return problem(statusFor(exception), exception.code(), exception.getMessage());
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

    @ExceptionHandler({
            ConstraintViolationException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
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

    private HttpStatus statusFor(DomainException exception) {
        if (exception instanceof AccountNotFoundException || exception instanceof MovementNotFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        if (exception instanceof InsufficientFundsException) {
            return HttpStatus.valueOf(422);
        }
        if (exception instanceof DuplicateAccountNumberException
                || exception instanceof AccountInactiveException
                || exception instanceof CustomerInactiveException
                || exception instanceof MovementAlreadyReversedException
                || exception instanceof OpeningMovementImmutableException) {
            return HttpStatus.CONFLICT;
        }
        return HttpStatus.BAD_REQUEST;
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
