package de.rwth.matchday.calendar.adapter.in.web.parser;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CalendarParserFactory {
    private final Map<CalendarFileFormat, CalendarFileParser> parsers;

    public CalendarParserFactory(List<CalendarFileParser> availableParsers) {
        this.parsers = availableParsers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        CalendarFileParser::supportedFormat,
                        Function.identity()));
    }

    public CalendarFileParser getParser(CalendarFileFormat format) {
        CalendarFileParser parser = parsers.get(format);
        if (parser == null) {
            throw new IllegalArgumentException("No parser registered for format: " + format);
        }
        return parser;
    }
}