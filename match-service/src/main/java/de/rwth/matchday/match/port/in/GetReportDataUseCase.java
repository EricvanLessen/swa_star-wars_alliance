package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.match.MatchId;
import de.rwth.matchday.match.domain.model.match.OpponentTeam;

import java.time.LocalDate;
import java.util.List;

//Todo Temporary
public interface GetReportDataUseCase {
    public record ReportData(MatchId matchId, String team, OpponentTeam opponent,
                             int ownGames, int opponentGames, List<String> highlights){

    }
    public ReportData getReportData(MatchId matchId);
}
