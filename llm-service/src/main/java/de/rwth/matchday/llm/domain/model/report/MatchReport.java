package de.rwth.matchday.llm.domain.model.report;

import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;

/**
 * Value Object: text written by the language model.
 */
public record MatchReport(String text) {

    public MatchReport {
        if (text == null || text.isBlank()) {
            throw new InvalidModelAnswerException("Das Sprachmodell hat keinen Spielbericht geliefert.");
        }
    }
}
