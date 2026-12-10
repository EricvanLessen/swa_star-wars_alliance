package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class MatchIsAlreadyDecidedException extends InvalidStateException {
    public MatchIsAlreadyDecidedException() {
        super("Das Spiel ist bereits entschieden! kein weiterer Satz kann hinzugefügt werden!", "INDIVIDUAL_MATCH_IS_ALREADY_DECIDED");
    }
}
