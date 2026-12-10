package de.rwth.matchday.common.messages;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import java.util.Set;

import static jakarta.validation.Validation.buildDefaultValidatorFactory;

/**
 * Self validation of commands (Buckpal / Exercise 4, slide "Implementation of Self Validation").
 */
public final class Validation {

    // the factory is never closed on purpose - the validator lives as long as the application
    private static final Validator validator = buildDefaultValidatorFactory().getValidator();

    private Validation() {
    }

    /**
     * Evaluates all Bean Validation annotations on the subject.
     */
    public static <T> void validate(T subject) {
        Set<ConstraintViolation<T>> violations = validator.validate(subject);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
