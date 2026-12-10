package de.rwth.matchday.calendar.port.in;

import de.rwth.matchday.calendar.domain.MatchId;
import java.util.List;

public interface SendMatchRemindersUseCase {
    List<MatchId> sendDueReminders();
}