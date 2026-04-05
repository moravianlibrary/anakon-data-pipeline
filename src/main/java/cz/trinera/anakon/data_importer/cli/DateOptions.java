package cz.trinera.anakon.data_importer.cli;

import picocli.CommandLine;

import java.time.LocalDate;

public class DateOptions {
    @CommandLine.Option(names = {"-d", "--date"}, description = "Specific export date (format: yyyy-MM-dd)")
    LocalDate exportDate;

    @CommandLine.Option(names = {"-y", "--yesterday"}, description = "Use yesterday's date")
    boolean yesterday;

    @CommandLine.Option(names = {"--days-ago"}, description = "Relative date (e.g. 1 for yesterday, 7 for last week)")
    Integer daysAgo;

    public LocalDate getDate() {
        if (exportDate != null) {
            return exportDate;
        }
        if (yesterday) {
            return LocalDate.now().minusDays(1);
        }
        if (daysAgo != null) {
            return LocalDate.now().minusDays(daysAgo);
        }
        throw new IllegalStateException("Invalid date options");
    }
}
