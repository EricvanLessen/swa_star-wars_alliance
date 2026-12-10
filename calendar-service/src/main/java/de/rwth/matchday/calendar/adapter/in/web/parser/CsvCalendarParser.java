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
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CsvCalendarParser implements CalendarFileParser {

    private static final ZoneId CLUB_ZONE = ZoneId.of("Europe/Berlin");
    private static final List<DateTimeFormatter> LOCAL_FORMATS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
    );
    private static final List<String> REQUIRED_COLUMNS = List.of(
            "matchday", "starttimestamp", "endtimestamp",
            "hometeam", "guestteam", "matchlocation", "season"
    );

    @Override
    public CalendarFileFormat supportedFormat() {
        return CalendarFileFormat.CSV;
    }

    @Override
    public List<LeagueFixture> parse(InputStream input) {
        List<LeagueFixture> fixtures = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new IllegalArgumentException("CSV file is empty");
            }

            headerLine = headerLine.replace("\uFEFF", "");
            char delimiter = headerLine.contains(";") ? ';' : ',';
            Map<String, Integer> headers = indexHeaders(headerLine, delimiter);

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;

                List<String> cols = splitCsvLine(line, delimiter);
                fixtures.add(parseRow(cols, headers, lineNumber));
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read CSV stream: " + e.getMessage(), e);
        }

        return List.copyOf(fixtures);
    }

    private LeagueFixture parseRow(List<String> cols, Map<String, Integer> headers, int line) {
        int matchDay         = parsePositiveInt(cols, headers, "matchday", line);
        Instant start        = parseTimestamp(cols, headers, "starttimestamp", line);
        Instant end          = parseTimestamp(cols, headers, "endtimestamp", line);
        String homeTeam      = requiredString(cols, headers, "hometeam", line);
        String guestTeam     = requiredString(cols, headers, "guestteam", line);
        String matchLocation = rawCell(cols, headers, "matchlocation");
        String season        = requiredString(cols, headers, "season", line);

        try {
            return new LeagueFixture(
                    matchDay,
                    new MatchTimeSlot(start, end),
                    homeTeam,
                    guestTeam,
                    matchLocation,
                    season
            );
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Line " + line + ": " + e.getMessage(), e);
        }
    }

    private Map<String, Integer> indexHeaders(String headerLine, char delimiter) {
        List<String> names = splitCsvLine(headerLine, delimiter);
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < names.size(); i++) {
            map.put(names.get(i).strip().toLowerCase(Locale.ROOT), i);
        }
        for (String required : REQUIRED_COLUMNS) {
            if (!map.containsKey(required)) {
                throw new IllegalArgumentException("Missing required CSV column: " + required);
            }
        }
        return map;
    }

    private String rawCell(List<String> cols, Map<String, Integer> headers, String key) {
        Integer idx = headers.get(key);
        if (idx == null || idx >= cols.size()) return "";
        return cols.get(idx).strip();
    }

    private String requiredString(List<String> cols, Map<String, Integer> headers, String key, int line) {
        String value = rawCell(cols, headers, key);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Line " + line + ": '" + key + "' must not be blank");
        }
        return value;
    }

    private int parsePositiveInt(List<String> cols, Map<String, Integer> headers, String key, int line) {
        String raw = requiredString(cols, headers, key, line);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Line " + line + ": '" + key + "' must be an integer, got: " + raw);
        }
    }

    private Instant parseTimestamp(List<String> cols, Map<String, Integer> headers, String key, int line) {
        String raw = requiredString(cols, headers, key, line);
        try {
            return Instant.parse(raw);
        } catch (DateTimeParseException ignored) {}

        for (DateTimeFormatter fmt : LOCAL_FORMATS) {
            try {
                return LocalDateTime.parse(raw, fmt).atZone(CLUB_ZONE).toInstant();
            } catch (DateTimeParseException ignored) {}
        }
        throw new IllegalArgumentException("Line " + line + ": invalid timestamp for '" + key + "': " + raw);
    }

    private List<String> splitCsvLine(String line, char delimiter) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == delimiter && !inQuotes) {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        cells.add(current.toString());
        return cells;
    }
}