package cz.trinera.anakon.data_importer.common.file;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record DataSize(long bytes) {

    private static final Pattern PATTERN = Pattern.compile("^(\\d+)\\s*(B|KB|MB|GB|TB)?$", Pattern.CASE_INSENSITIVE);

    public static DataSize parse(String value) {
        Matcher m = PATTERN.matcher(value.trim());
        if (!m.matches()) throw new IllegalArgumentException("Invalid data size: '" + value + "' (expected e.g. '5MB', '500KB')");
        long amount = Long.parseLong(m.group(1));
        String unit = m.group(2);
        if (unit == null) return new DataSize(amount);
        return switch (unit.toUpperCase()) {
            case "B"  -> new DataSize(amount);
            case "KB" -> new DataSize(amount * 1_024);
            case "MB" -> new DataSize(amount * 1_024 * 1_024);
            case "GB" -> new DataSize(amount * 1_024 * 1_024 * 1_024);
            case "TB" -> new DataSize(amount * 1_024 * 1_024 * 1_024 * 1_024);
            default   -> throw new IllegalArgumentException("Unknown unit: " + unit);
        };
    }

    public static DataSize ofMegabytes(long mb) {
        return new DataSize(mb * 1_024 * 1_024);
    }

    public long toBytes() {
        return bytes;
    }
}
