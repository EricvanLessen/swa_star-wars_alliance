package de.rwth.matchday.lineup.domain.model.exception;


import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;

// R6: the captain who proposed the lineup confirms it after the review
public class OnlyProposerCanConfirmException extends BusinessRuleViolation {
    public OnlyProposerCanConfirmException(PlayerId confirmer, PlayerId proposer) {
        super("Nur der vorschlagende Spieler " + proposer + " darf die Aufstellung bestätigen, nicht " + confirmer + ".", "ONLY_PROPOSER_CAN_CONFIRM_EXCEPTION");
    }
}
