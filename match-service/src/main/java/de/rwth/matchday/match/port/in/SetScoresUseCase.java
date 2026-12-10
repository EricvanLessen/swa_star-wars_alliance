package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.adapter.in.web.MatchController;
import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatchId;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

public interface SetScoresUseCase {
    public record SetScoresCommand(MatchId matchId, IndividualMatchId individualMatchId, List<SetScore> setScores){

    }
    public Match setScores(SetScoresCommand setScoresCommand);
}
