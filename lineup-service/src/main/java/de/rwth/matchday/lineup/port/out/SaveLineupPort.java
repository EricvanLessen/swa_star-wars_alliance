package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.lineup.Lineup;

public interface SaveLineupPort {

    void saveLineup(Lineup lineup);
}
