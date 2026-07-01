package com.busgo.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(SeatLockException.class)
    public ProblemDetail handleSeatLock(SeatLockException ex) {
        return problem(HttpStatus.CONFLICT, "seat-lock-conflict", ex.getMessage());
    }

    @ExceptionHandler(BookingException.class)
    public ProblemDetail handleBooking(BookingException ex) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "booking-error", ex.getMessage());
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    public ProblemDetail handleStateTransition(InvalidStateTransitionException ex) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "invalid-state", ex.getMessage());
    }

    @ExceptionHandler(PaymentException.class)
    public ProblemDetail handlePayment(PaymentException ex) {
        return problem(HttpStatus.BAD_GATEWAY, "payment-error", ex.getMessage());
    }

    @ExceptionHandler(InvalidGoogleTokenException.class)
    public ProblemDetail handleGoogle(InvalidGoogleTokenException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "invalid-google-token", ex.getMessage());
    }

    @ExceptionHandler(TooManyAttemptsException.class)
    public ProblemDetail handleRateLimit(TooManyAttemptsException ex) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "too-many-attempts", ex.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "resource-not-found", ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(UnauthorizedException ex) {
        return problem(HttpStatus.FORBIDDEN, "forbidden", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> violations = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
            .forEach(e -> violations.put(e.getField(), e.getDefaultMessage()));
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "validation-failed",
            "Request validation failed");
        pd.setProperty("violations", violations);
        return pd;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDbConstraint(DataIntegrityViolationException ex) {
        // uk_schedule_seat fired — the absolute last line of defence caught a double-booking
        if (ex.getMessage() != null && ex.getMessage().contains("uk_schedule_seat")) {
            log.error("DOUBLE-BOOKING INTERCEPTED BY DB CONSTRAINT: {}", ex.getMessage());
            return problem(HttpStatus.CONFLICT, "seat-double-booking",
                "This seat was just booked. Please select another seat.");
        }
        return problem(HttpStatus.CONFLICT, "data-conflict",
            "A data conflict occurred. Please try again.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest req) {
        log.error("Unhandled exception [{}] {}: {}",
            req.getMethod(), req.getRequestURI(), ex.getMessage(), ex);
        ProblemDetail pd = problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error",
            "An unexpected error occurred. Please contact support.");
        pd.setProperty("traceId", MDC.get("traceId"));
        return pd;
    }

    private ProblemDetail problem(HttpStatus status, String type, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create("https://api.busgo.ng/errors/" + type));
        return pd;
    }
}
