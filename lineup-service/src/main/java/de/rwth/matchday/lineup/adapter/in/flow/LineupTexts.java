package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.lineup.domain.model.lineup.DoublesPair;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.recommendation.PositionChange;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.out.LoadPlayerNamesPort;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Human-readable texts for the Tasklist forms (the captain should not have to read UUIDs).
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class LineupTexts {
    private final LoadPlayerNamesPort loadPlayerNamesPort;

    public String composition(LineupComposition composition) {
        List<PlayerId> players = new ArrayList<>(composition.singles());
        composition.doubles().forEach(pair -> {
            players.add(pair.first());
            players.add(pair.second());
        });
        Map<PlayerId, String> names = loadPlayerNamesPort.loadPlayerNames(players);
        List<String> singles = new ArrayList<>();
        for (int i = 0; i < composition.singles().size(); i++) {
            singles.add((i + 1) + ". " + name(names, composition.singles().get(i)));
        }
        String doubles = composition.doubles().stream()
                .map(pair -> pair(names, pair))
                .collect(Collectors.joining(", "));
        return "Einzel: " + String.join(", ", singles) + " | Doppel: " + doubles;
    }

    public String changes(List<PositionChange> changes) {
        List<PlayerId> players = new ArrayList<>();
        changes.forEach(change -> {
            players.add(change.plannedPlayer());
            players.add(change.suggestedPlayer());
        });
        Map<PlayerId, String> names = loadPlayerNamesPort.loadPlayerNames(players);
        return changes.stream()
                .map(change -> "Position " + change.position() + ": " + name(names, change.plannedPlayer())
                        + " -> " + name(names, change.suggestedPlayer()))
                .collect(Collectors.joining(", "));
    }

    private static String pair(Map<PlayerId, String> names, DoublesPair pair) {
        return name(names, pair.first()) + "/" + name(names, pair.second());
    }

    private static String name(Map<PlayerId, String> names, PlayerId playerId) {
        return names.getOrDefault(playerId, playerId.playerId().toString());
    }
}
