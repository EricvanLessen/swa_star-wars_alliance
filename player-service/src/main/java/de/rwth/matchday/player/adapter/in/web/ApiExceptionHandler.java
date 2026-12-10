package de.rwth.matchday.player.adapter.in.web;

import de.rwth.matchday.player.domain.exception.BusinessRuleViolation;
import de.rwth.matchday.player.domain.exception.DomainException;
import de.rwth.matchday.player.domain.exception.InvalidStateException;
import de.rwth.matchday.player.domain.exception.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * this class was heavily programmed with the help of AI - I(Lennard) had no Idea how to cleanly add the exception handling to the Rest Controller
 */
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
    // --- Safety net: bugs, NPEs, everything unexpected ---------------------

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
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
