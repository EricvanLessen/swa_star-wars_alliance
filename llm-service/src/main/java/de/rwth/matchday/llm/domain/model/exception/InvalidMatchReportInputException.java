package de.rwth.matchday.llm.domain.model.exception;

import de.rwth.matchday.llm.domain.exception.BusinessRuleViolation;

public class InvalidMatchReportInputException extends BusinessRuleViolation {
    public InvalidMatchReportInputException(String message) {
        super(message, "INVALID_MATCH_REPORT_INPUT_EXCEPTION");
    }
}
