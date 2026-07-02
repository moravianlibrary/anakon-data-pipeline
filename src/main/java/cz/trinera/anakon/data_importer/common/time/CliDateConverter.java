package cz.trinera.anakon.data_importer.common.time;

import picocli.CommandLine;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class CliDateConverter implements CommandLine.ITypeConverter<LocalDate> {
    @Override
    public LocalDate convert(String value) throws Exception {
        return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy"));
    }
}
