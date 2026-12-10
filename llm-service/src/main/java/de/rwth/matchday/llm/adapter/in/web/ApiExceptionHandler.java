package de.rwth.matchday.llm.adapter.in.web;

import de.rwth.matchday.llm.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.llm.domain.exception.BusinessRuleViolation;
import de.rwth.matchday.llm.domain.exception.DomainException;
import de.rwth.matchday.llm.domain.exception.InvalidStateException;
import de.rwth.matchday.llm.domain.exception.NotFoundException;
import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;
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
 * Same structure as in lineup-/match-service: RFC 9457 ProblemDetail with a machine readable "code".
 */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(InvalidStateException.class)
    ProblemDetail handleInvalidState(InvalidStateException e) {
        return problem(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(BusinessRuleViolation.class)
    ProblemDetail handleRuleViolation(BusinessRuleViolation e) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, e);
    }

    // the model answered, but unusable - the request was fine, the upstream was not
    @ExceptionHandler(InvalidModelAnswerException.class)
    ProblemDetail handleInvalidModelAnswer(InvalidModelAnswerException e) {
        log.warn("{}", e.getMessage());
        return problem(HttpStatus.BAD_GATEWAY, e);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail handleInvalidInput(ConstraintViolationException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, "Die Anfrage ist unvollständig oder ungültig.");
        pd.setProperty("code", "VALIDATION_EXCEPTION");
        List<Map<String, String>> errors = e.getConstraintViolations().stream()
                .map(violation -> Map.of("field", violation.getPropertyPath().toString(), "message", violation.getMessage()))
                .toList();
        pd.setProperty("errors", errors);
        return pd;
    }

    @ExceptionHandler(ExternalServiceUnavailableException.class)
    ProblemDetail handleDownstreamUnavailable(ExternalServiceUnavailableException e) {
        log.warn("{}", e.getMessage(), e.getCause());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        pd.setProperty("code", e.code());
        return pd;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
        pd.setProperty("code", "INTERNAL_ERROR");
        return pd;
    }

    private ProblemDetail problem(HttpStatus status, DomainException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        pd.setProperty("code", e.code());
        return pd;
    }
}
