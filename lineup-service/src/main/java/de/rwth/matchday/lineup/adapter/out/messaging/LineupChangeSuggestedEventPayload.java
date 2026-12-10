package de.rwth.matchday.lineup.adapter.out.messaging;

import de.rwth.matchday.lineup.adapter.out.messaging.LineupConfirmedEventPayload.DoublesPosition;
import de.rwth.matchday.lineup.adapter.out.messaging.LineupConfirmedEventPayload.SinglesPosition;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published language of the lineup context (data of a LineupChangeSuggestedEvent message).
 * suggestedSingles/suggestedDoubles have the same format as in LineupConfirmedEvent.
 *
 * @param triggeredByMatchId the played match whose result updated the ranking, null if the captain asked
 */
public record LineupChangeSuggestedEventPayload(UUID recommendationId,
                                                UUID lineupId,
                                                UUID matchId,
                                                UUID teamId,
                                                String trigger,
                                                UUID triggeredByMatchId,
                                                String source,
                                                List<PositionChangeBody> changes,
                                                List<SinglesPosition> suggestedSingles,
                                                List<DoublesPosition> suggestedDoubles,
                                                String rationale,
                                                Instant suggestedAt) {

    public record PositionChangeBody(int position, UUID plannedPlayerId, UUID suggestedPlayerId) {
    }

    public static LineupChangeSuggestedEventPayload from(LineupChangeSuggested event) {
        return new LineupChangeSuggestedEventPayload(event.recommendationId().recommendationId(), event.lineupId().lineupId(),
                event.matchId().matchId(), event.teamId().teamId(), event.trigger().name(),
                event.triggeringMatchId() == null ? null : event.triggeringMatchId().matchId(), event.source().name(),
                event.changes().stream().map(change -> new PositionChangeBody(change.position(),
                        change.plannedPlayer().playerId(), change.suggestedPlayer().playerId())).toList(),
                LineupConfirmedEventPayload.singlesOf(event.suggestion()), LineupConfirmedEventPayload.doublesOf(event.suggestion()),
                event.rationale(), event.suggestedAt());
    }
}
