package cz.trinera.anakon.data_importer.common.time;

import picocli.CommandLine;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class FlexibleDateConverter implements CommandLine.ITypeConverter<LocalDate> {

    @Override
    public LocalDate convert(String value) {
        LocalDate now = parseToday(value);
        if (now != null) return now;

        LocalDate minusDays = parseYesterday(value);
        if (minusDays != null) return minusDays;

        LocalDate daysAgo = parseDaysAgo(value);
        if (daysAgo != null) return daysAgo;

        return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy"));
    }

    private static LocalDate parseToday(String value) {
        if ("today".equalsIgnoreCase(value)) {
            return LocalDate.now();
        }
        return null;
    }

    private static LocalDate parseYesterday(String value) {
        if ("yesterday".equalsIgnoreCase(value)) {
            return LocalDate.now().minusDays(1);
        }
        return null;
    }

    private static LocalDate parseDaysAgo(String value) {
        try {
            int daysAgo = Integer.parseInt(value);
            return LocalDate.now().minusDays(daysAgo);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}