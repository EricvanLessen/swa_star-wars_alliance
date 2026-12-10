package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.lineup.LineupConfirmed;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;

public interface PublishLineupEventPort {

    void publishLineupConfirmed(LineupConfirmed event);

    void publishLineupChangeSuggested(LineupChangeSuggested event);
}
