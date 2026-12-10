package de.rwth.matchday.calendar.adapter.in.web.parser;

import java.util.Locale;

public enum CalendarFileFormat {
    CSV, ICS;

    public static CalendarFileFormat fromFilenameOrContentType(String filename, String contentType) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);

        if (name.endsWith(".csv") || type.contains("text/csv")) return CSV;
        if (name.endsWith(".ics") || type.contains("text/calendar")) return ICS;
        throw new IllegalArgumentException("Unsupported calendar file format: " + filename);
    }
}