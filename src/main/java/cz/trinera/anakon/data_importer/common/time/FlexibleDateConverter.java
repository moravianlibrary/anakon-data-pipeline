package cz.trinera.anakon.data_importer.common.time;

import picocli.CommandLine;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

public class FlexibleDateConverter implements CommandLine.ITypeConverter<LocalDate> {

    @Override
    public LocalDate convert(String value) {
        LocalDate now = parseToday(value);
        if (now != null) return now;

        LocalDate minusDays = parseYesterday(value);
        if (minusDays != null) return minusDays;

        LocalDate daysAgo = parseDaysAgo(value);
        if (daysAgo != null) return daysAgo;

        LocalDate lastWeekday = parseLastWeekday(value);
        if (lastWeekday != null) return lastWeekday;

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

    private static LocalDate parseLastWeekday(String value) {
        try {
            DayOfWeek dow = DayOfWeek.valueOf(value.toUpperCase());
            return LocalDate.now().with(TemporalAdjusters.previousOrSame(dow));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}