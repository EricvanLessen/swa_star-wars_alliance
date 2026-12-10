package de.rwth.matchday.calendar.adapter.in.web.parser;

import de.rwth.matchday.calendar.domain.LeagueFixture;
import de.rwth.matchday.calendar.domain.MatchTimeSlot;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class IcsCalendarParser implements CalendarFileParser {

    private static final ZoneId CLUB_ZONE = ZoneId.of("Europe/Berlin");
    private static final DateTimeFormatter ICS_UTC =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter ICS_LOCAL =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    @Override
    public CalendarFileFormat supportedFormat() {
        return CalendarFileFormat.ICS;
    }

    @Override
    public List<LeagueFixture> parse(InputStream input) {
        List<String> unfolded = unfoldLines(input);
        List<LeagueFixture> fixtures = new ArrayList<>();

        Map<String, String> eventFields = null;
        int eventIndex = 0;

        for (String line : unfolded) {
            if ("BEGIN:VEVENT".equalsIgnoreCase(line)) {
                eventFields = new HashMap<>();
                eventIndex++;
            } else if ("END:VEVENT".equalsIgnoreCase(line)) {
                if (eventFields != null) {
                    fixtures.add(toFixture(eventFields, eventIndex));
                    eventFields = null;
                }
            } else if (eventFields != null) {
                int colon = line.indexOf(':');
                if (colon > 0) {
                    String keyPart = line.substring(0, colon).strip();
                    String valuePart = unescapeIcsText(line.substring(colon + 1).strip());
                    eventFields.put(keyPart, valuePart);
                }
            }
        }

        if (fixtures.isEmpty()) {
            throw new IllegalArgumentException("ICS file contains no VEVENT entries");
        }
        return List.copyOf(fixtures);
    }

    private LeagueFixture toFixture(Map<String, String> fields, int index) {
        Instant start = parseIcsTimestamp(fields, "DTSTART", index);
        Instant end = hasPrefix(fields, "DTEND")
                ? parseIcsTimestamp(fields, "DTEND", index)
                : start.plusSeconds(2 * 3600L);

        String summary = findValue(fields, "SUMMARY");
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("VEVENT #" + index + ": SUMMARY is required");
        }
        String[] teams = splitTeams(summary, index);

        String location = findValue(fields, "LOCATION");
        int matchDay = parseOptionalMatchDay(findValue(fields, "X-MATCHDAY"), index);
        String season = findValue(fields, "X-SEASON");
        if (season == null || season.isBlank()) {
            season = deriveSeason(start);
        }

        try {
            return new LeagueFixture(
                    matchDay,
                    new MatchTimeSlot(start, end),
                    teams[0],
                    teams[1],
                    location == null ? "" : location,
                    season
            );
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("VEVENT #" + index + ": " + e.getMessage(), e);
        }
    }

    private List<String> unfoldLines(InputStream input) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String raw;
            while ((raw = reader.readLine()) != null) {
                if ((raw.startsWith(" ") || raw.startsWith("\t")) && !lines.isEmpty()) {
                    int last = lines.size() - 1;
                    lines.set(last, lines.get(last) + raw.substring(1));
                } else {
                    lines.add(raw.replace("\uFEFF", "").stripTrailing());
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read ICS stream: " + e.getMessage(), e);
        }
        return lines;
    }

    private boolean hasPrefix(Map<String, String> fields, String name) {
        return fields.keySet().stream().anyMatch(k -> k.equalsIgnoreCase(name) || k.toUpperCase().startsWith(name + ";"));
    }

    private String findValue(Map<String, String> fields, String name) {
        return fields.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(name) || e.getKey().toUpperCase().startsWith(name + ";"))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private Instant parseIcsTimestamp(Map<String, String> fields, String name, int index) {
        var entry = fields.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(name) || e.getKey().toUpperCase().startsWith(name + ";"))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("VEVENT #" + index + ": " + name + " is required"));

        String key = entry.getKey();
        String value = entry.getValue();

        try {
            if (value.endsWith("Z")) {
                return Instant.from(ICS_UTC.parse(value));
            }
            ZoneId zone = extractTzid(key);
            return LocalDateTime.parse(value, ICS_LOCAL).atZone(zone).toInstant();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("VEVENT #" + index + ": invalid " + name + " '" + value + "'");
        }
    }

    private ZoneId extractTzid(String key) {
        for (String param : key.split(";")) {
            if (param.toUpperCase().startsWith("TZID=")) {
                return ZoneId.of(param.substring(5).strip());
            }
        }
        return CLUB_ZONE;
    }

    private String[] splitTeams(String summary, int index) {
        String[] parts = summary.split("\\s+[-\\u2013:]\\s+|\\s+vs\\.?\\s+", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new IllegalArgumentException(
                    "VEVENT #" + index + ": SUMMARY must have format '<HomeTeam> - <GuestTeam>', got: " + summary);
        }
        return new String[]{parts[0].strip(), parts[1].strip()};
    }

    private int parseOptionalMatchDay(String raw, int index) {
        if (raw == null || raw.isBlank()) return 1;
        try {
            return Integer.parseInt(raw.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("VEVENT #" + index + ": invalid X-MATCHDAY: " + raw);
        }
    }

    private String deriveSeason(Instant start) {
        ZonedDateTime zdt = start.atZone(CLUB_ZONE);
        int year = zdt.getYear();
        int startYear = zdt.getMonthValue() >= 8 ? year : year - 1;
        return startYear + "-" + String.format("%02d", (startYear + 1) % 100);
    }

    private String unescapeIcsText(String text) {
        return text.replace("\\,", ",").replace("\\;", ";").replace("\\n", " ");
    }
}