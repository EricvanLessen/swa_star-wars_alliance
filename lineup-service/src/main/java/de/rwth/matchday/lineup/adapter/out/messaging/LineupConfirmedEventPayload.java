package de.rwth.matchday.lineup.adapter.out.messaging;

import com.fasterxml.jackson.annotation.JsonInclude;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.lineup.LineupConfirmed;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Published language of the lineup context (data of a LineupConfirmedEvent message).
 * Plain JSON types only - consumers must not depend on lineup's domain classes.
 */
public record LineupConfirmedEventPayload(UUID lineupId,
                                          UUID matchId,
                                          UUID teamId,
                                          String format,
                                          List<SinglesPosition> singles,
                                          List<DoublesPosition> doubles,
                                          UUID confirmedBy,
                                          Instant confirmedAt,
                                          @JsonInclude(JsonInclude.Include.NON_NULL) UUID scheduleId) {

    public record SinglesPosition(int position, UUID playerId) {
    }

    public record DoublesPosition(int position, List<UUID> playerIds) {
    }

    public static LineupConfirmedEventPayload from(LineupConfirmed event) {
        return new LineupConfirmedEventPayload(event.lineupId().lineupId(), event.matchId().matchId(),
                event.teamId().teamId(), event.format().name(), singlesOf(event.composition()), doublesOf(event.composition()),
                event.confirmedBy().playerId(), event.confirmedAt(), event.scheduleId());
    }

    static List<SinglesPosition> singlesOf(LineupComposition composition) {
        List<SinglesPosition> singles = new ArrayList<>();
        for (int i = 0; i < composition.singles().size(); i++) {
            singles.add(new SinglesPosition(i + 1, composition.singles().get(i).playerId()));
        }
        return singles;
    }

    static List<DoublesPosition> doublesOf(LineupComposition composition) {
        List<DoublesPosition> doubles = new ArrayList<>();
        for (int i = 0; i < composition.doubles().size(); i++) {
            var pair = composition.doubles().get(i);
            doubles.add(new DoublesPosition(i + 1, List.of(pair.first().playerId(), pair.second().playerId())));
        }
        return doubles;
    }
}
