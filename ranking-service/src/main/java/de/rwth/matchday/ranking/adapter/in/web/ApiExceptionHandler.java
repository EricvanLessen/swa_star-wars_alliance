package de.rwth.matchday.ranking.adapter.in.web;

import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;
import de.rwth.matchday.ranking.domain.exception.DomainException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.Map;

/**
 * Same structure as the ApiExceptionHandler of lineup-/match-service: RFC 9457 ProblemDetail with a machine readable
 * "code". An invalid result (set scores, players, season, ...) is a bad request: 400. Malformed JSON, unknown enum
 * values and wrong UUIDs -> 400 by the base class.
 */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessRuleViolation.class)
    ProblemDetail handleRuleViolation(BusinessRuleViolation e) {
        return problem(HttpStatus.BAD_REQUEST, e);
    }

    // input validation of the commands (Validation.validate in the constructor)
    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail handleInvalidInput(ConstraintViolationException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Die Anfrage ist unvollständig oder ungültig.");
        pd.setProperty("code", "VALIDATION_EXCEPTION");
        var errors = e.getConstraintViolations().stream()
                .map(violation -> Map.of("field", violation.getPropertyPath().toString(), "message", violation.getMessage()))
                .toList();
        pd.setProperty("errors", errors);
        return pd;
    }

    @ExceptionHandler(RequestIdMismatchException.class)
    ProblemDetail handleIdMismatch(RequestIdMismatchException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        pd.setProperty("code", "ID_MISMATCH_EXCEPTION");
        return pd;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleIllegalArgument(IllegalArgumentException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        pd.setProperty("code", "INVALID_ARGUMENT");
        return pd;
    }

    // --- Safety net: bugs, NPEs, everything unexpected ---------------------

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
        pd.setProperty("code", "INTERNAL_ERROR");
        return pd;
    }

    // --- helper ------------------------------------------------------------

    private ProblemDetail problem(HttpStatus status, DomainException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        pd.setProperty("code", e.code());
        return pd;
    }
}