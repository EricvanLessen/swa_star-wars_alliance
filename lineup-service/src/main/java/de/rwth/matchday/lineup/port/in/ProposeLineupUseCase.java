package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.lineup.DoublesPair;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public interface ProposeLineupUseCase {

    record ProposeLineupCommand(@NotNull MatchId matchId,
                                @NotNull TeamId teamId,
                                @NotNull PlayerId proposedBy,
                                @NotEmpty List<@NotNull PlayerId> singles,
                                @NotEmpty List<@NotNull DoublesPair> doubles,
                                UUID scheduleId) {

        public ProposeLineupCommand(MatchId matchId, TeamId teamId, PlayerId proposedBy,
                                    List<PlayerId> singles, List<DoublesPair> doubles) {
            this(matchId, teamId, proposedBy, singles, doubles, null);
        }

        public ProposeLineupCommand(MatchId matchId, TeamId teamId, PlayerId proposedBy,
                                    List<PlayerId> singles, List<DoublesPair> doubles, UUID scheduleId) {
            this.matchId = matchId;
            this.teamId = teamId;
            this.proposedBy = proposedBy;
            this.singles = singles;
            this.doubles = doubles;
            this.scheduleId = scheduleId;
            Validation.validate(this);
        }
    }

    Lineup propose(ProposeLineupCommand command);
}