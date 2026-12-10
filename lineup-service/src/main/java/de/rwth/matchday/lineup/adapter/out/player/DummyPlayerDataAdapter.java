package de.rwth.matchday.lineup.adapter.out.player;

import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadPlayerNamesPort;
import de.rwth.matchday.lineup.port.out.LoadSquadPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Dummy data with fixed ids instead of player-service (lineup.squad.source=dummy) - for running lineup-service
 * alone, e.g. while integrating the messaging. The ids are used in docs/exercise-5/examples.
 */
@Component
@ConditionalOnProperty(name = "lineup.squad.source", havingValue = "dummy")
public class DummyPlayerDataAdapter implements LoadSquadPort, LoadPlayerNamesPort {
    public static final TeamId HERREN_1 = new TeamId("11111111-1111-1111-1111-000000000001"); // SIX_PLAYER, 8 players
    public static final TeamId HERREN_4 = new TeamId("11111111-1111-1111-1111-000000000004"); // FOUR_PLAYER, 5 players

    private final Map<TeamId, Squad> squads = new LinkedHashMap<>();
    private final Map<PlayerId, String> names = new LinkedHashMap<>();

    public DummyPlayerDataAdapter() {
        addTeam(HERREN_1, MatchFormat.SIX_PLAYER, 1, List.of("Anton Albers", "Ben Becker", "Christian Conrads", "David Dahmen",
                "Emil Esser", "Finn Frings", "Georg Goertz", "Hannes Hilgers"));
        addTeam(HERREN_4, MatchFormat.FOUR_PLAYER, 4, List.of("Ingo Ingenhoven", "Jonas Jansen", "Karl Kreutz",
                "Lukas Lennartz", "Moritz Mertens"));
    }

    private void addTeam(TeamId teamId, MatchFormat format, int teamNumber, List<String> playerNames) {
        List<PlayerId> members = new ArrayList<>();
        for (int i = 0; i < playerNames.size(); i++) {
            PlayerId playerId = new PlayerId(UUID.fromString(String.format("22222222-2222-2222-%04d-%012d", teamNumber, i + 1)));
            members.add(playerId);
            names.put(playerId, playerNames.get(i));
        }
        squads.put(teamId, new Squad(teamId, format, members));
    }

    @Override
    public Squad loadSquad(TeamId teamId) {
        return squads.get(teamId);
    }

    @Override
    public Map<PlayerId, String> loadPlayerNames(Collection<PlayerId> playerIds) {
        Map<PlayerId, String> result = new LinkedHashMap<>();
        playerIds.stream().filter(names::containsKey).forEach(playerId -> result.put(playerId, names.get(playerId)));
        return result;
    }
}
