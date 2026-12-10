package de.rwth.matchday.calendar.adapter.in.web.parser;

import de.rwth.matchday.calendar.domain.LeagueFixture;
import java.io.InputStream;
import java.util.List;

public interface CalendarFileParser {
    CalendarFileFormat supportedFormat();
    List<LeagueFixture> parse(InputStream input);
}