package de.rwth.matchday.calendar.adapter.in.web;

import de.rwth.matchday.calendar.adapter.in.web.parser.CalendarFileFormat;
import de.rwth.matchday.calendar.adapter.in.web.parser.CalendarParserFactory;
import de.rwth.matchday.calendar.domain.LeagueFixture;
import de.rwth.matchday.calendar.domain.MatchId;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.domain.TeamId;
import de.rwth.matchday.calendar.port.in.GetScheduleUseCase;
import de.rwth.matchday.calendar.port.in.ImportFixturesUseCase;
import de.rwth.matchday.calendar.port.in.SendMatchRemindersUseCase;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/calendar")
public class CalendarController {

    private final CalendarParserFactory parserFactory;
    private final ImportFixturesUseCase importUseCase;
    private final GetScheduleUseCase scheduleUseCase;
    private final SendMatchRemindersUseCase reminderUseCase;

    public CalendarController(
            CalendarParserFactory parserFactory,
            ImportFixturesUseCase importUseCase,
            GetScheduleUseCase scheduleUseCase,
            SendMatchRemindersUseCase reminderUseCase) {
        this.parserFactory = parserFactory;
        this.importUseCase = importUseCase;
        this.scheduleUseCase = scheduleUseCase;
        this.reminderUseCase = reminderUseCase;
    }

    public record ScheduledMatchResponse(
            UUID matchId,
            int matchDay,
            Instant startTimestamp,
            Instant endTimestamp,
            String homeTeam,
            String guestTeam,
            String matchLocation,
            String season,
            Set<UUID> teamIds,
            boolean reminderSent) {
        static ScheduledMatchResponse from(ScheduledMatch m) {
            return new ScheduledMatchResponse(
                    m.getId().value(),
                    m.getMatchDay(),
                    m.getTimeSlot().start(),
                    m.getTimeSlot().end(),
                    m.getHomeTeam(),
                    m.getGuestTeam(),
                    m.getMatchLocation(),
                    m.getSeason(),
                    m.getTeamIds().stream().map(TeamId::value).collect(Collectors.toUnmodifiableSet()),
                    m.isReminderSent());
        }
    }

    public record ImportResponse(int created, int updated, List<ScheduledMatchResponse> matches) {
        static ImportResponse from(ImportFixturesUseCase.ImportResult result) {
            return new ImportResponse(
                    result.created(),
                    result.updated(),
                    result.matches().stream().map(ScheduledMatchResponse::from).toList());
        }
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResponse> importCalendar(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded calendar file must not be empty");
        }
        CalendarFileFormat format = CalendarFileFormat.fromFilenameOrContentType(
                file.getOriginalFilename(), file.getContentType());

        List<LeagueFixture> fixtures;
        try (InputStream in = file.getInputStream()) {
            fixtures = parserFactory.getParser(format).parse(in);
        }

        var result = importUseCase.importFixtures(new ImportFixturesUseCase.ImportFixturesCommand(fixtures));
        return ResponseEntity.status(HttpStatus.CREATED).body(ImportResponse.from(result));
    }

    @GetMapping("/matches")
    public List<ScheduledMatchResponse> list(@RequestParam(required = false) String season) {
        return scheduleUseCase.list(season).stream()
                .map(ScheduledMatchResponse::from)
                .toList();
    }

    @GetMapping("/matches/{id}")
    public ScheduledMatchResponse get(@PathVariable UUID id) {
        return ScheduledMatchResponse.from(scheduleUseCase.get(new MatchId(id)));
    }

    /** Convenience endpoint to trigger due 3-day reminders immediately during demos. */
    @PostMapping("/reminders/trigger")
    public List<UUID> triggerReminders() {
        return reminderUseCase.sendDueReminders().stream()
                .map(MatchId::value)
                .toList();
    }
}