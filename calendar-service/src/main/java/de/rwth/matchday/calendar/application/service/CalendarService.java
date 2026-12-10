package de.rwth.matchday.calendar.application.service;

import de.rwth.matchday.calendar.domain.LeagueFixture;
import de.rwth.matchday.calendar.domain.MatchId;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.domain.TeamId;
import de.rwth.matchday.calendar.port.in.GetScheduleUseCase;
import de.rwth.matchday.calendar.port.in.ImportFixturesUseCase;
import de.rwth.matchday.calendar.port.in.SendMatchRemindersUseCase;
import de.rwth.matchday.calendar.port.out.LoadScheduledMatchPort;
import de.rwth.matchday.calendar.port.out.PublishCalendarEventPort;
import de.rwth.matchday.calendar.port.out.ResolveTeamIdsPort;
import de.rwth.matchday.calendar.port.out.SaveScheduledMatchPort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CalendarService
        implements ImportFixturesUseCase, GetScheduleUseCase, SendMatchRemindersUseCase {

    private static final Logger log = LoggerFactory.getLogger(CalendarService.class);
    private static final Duration REMINDER_LEAD_TIME = Duration.ofDays(3);

    private final LoadScheduledMatchPort loadPort;
    private final SaveScheduledMatchPort savePort;
    private final ResolveTeamIdsPort resolveTeamIdsPort;
    private final PublishCalendarEventPort publishEventPort;
    private final Clock clock;

    public CalendarService(
            LoadScheduledMatchPort loadPort,
            SaveScheduledMatchPort savePort,
            ResolveTeamIdsPort resolveTeamIdsPort,
            PublishCalendarEventPort publishEventPort,
            Clock clock) {
        this.loadPort = loadPort;
        this.savePort = savePort;
        this.resolveTeamIdsPort = resolveTeamIdsPort;
        this.publishEventPort = publishEventPort;
        this.clock = clock;
    }

    @Override
    public ImportResult importFixtures(ImportFixturesCommand command) {
        if (command == null) throw new IllegalArgumentException("Import command is required");

        int created = 0;
        int updated = 0;
        List<ScheduledMatch> processed = new ArrayList<>();

        for (LeagueFixture fixture : command.fixtures()) {
            MatchId deterministicId = MatchId.fromKey(fixture.toKey());
            Set<TeamId> resolvedTeams = resolveTeamIdsPort.resolveTeamIds(
                    fixture.homeTeam(), fixture.guestTeam());
            var existing = loadPort.loadById(deterministicId);

            if (existing.isPresent()) {
                ScheduledMatch match = existing.get();
                match.updateTeamIds(resolvedTeams);
                boolean changed = match.reschedule(fixture.timeSlot(), fixture.matchLocation());
                savePort.save(match);
                if (changed) {
                    publishEventPort.publishMatchRescheduled(match);
                }
                processed.add(match);
                updated++;
            } else {
                ScheduledMatch match = ScheduledMatch.fromFixture(fixture, resolvedTeams);
                savePort.save(match);
                publishEventPort.publishMatchScheduled(match);
                processed.add(match);
                created++;
            }
        }

        if (!processed.isEmpty()) {
            publishEventPort.publishScheduleImported(List.copyOf(processed));
        }

        if (created > 0) {
            publishEventPort.publishScheduleImported(List.copyOf(processed));
        }

        return new ImportResult(created, updated, List.copyOf(processed));
    }

    @Override
    public List<MatchId> sendDueReminders() {
        Instant now = clock.instant();
        List<MatchId> reminded = new ArrayList<>();

        for (ScheduledMatch match : loadPort.loadAll()) {
            if (!match.isReminderDue(now, REMINDER_LEAD_TIME)) {
                continue;
            }
            try {
                publishEventPort.publishMatchReminder(match);
                match.markReminderSent();
                savePort.save(match);
                reminded.add(match.getId());
            } catch (Exception e) {
                log.error("Failed to send 3-day reminder for match {}: {}",
                        match.getId().value(), e.getMessage());
            }
        }
        return List.copyOf(reminded);
    }

    @Override
    public List<ScheduledMatch> list(String season) {
        if (season == null || season.isBlank()) {
            return loadPort.loadAll();
        }
        return loadPort.loadBySeason(season.strip());
    }

    @Override
    public ScheduledMatch get(MatchId id) {
        return loadPort.loadById(id)
                .orElseThrow(() -> new NoSuchElementException("Scheduled match not found: " + id.value()));
    }
}