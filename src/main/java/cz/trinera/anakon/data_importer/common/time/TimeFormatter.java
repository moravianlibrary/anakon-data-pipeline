package cz.trinera.anakon.data_importer.common.time;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class TimeFormatter {

    public static String toHumanReadable(Duration duration) {
        List<String> parts = new ArrayList<>();
        if (duration.toHoursPart() > 0)   parts.add(duration.toHoursPart() + "h");
        if (duration.toMinutesPart() > 0) parts.add(duration.toMinutesPart() + "m");
        if (duration.toSecondsPart() > 0) parts.add(duration.toSecondsPart() + "s");
        if (duration.toMillisPart() > 0)  parts.add(duration.toMillisPart() + "ms");
        return parts.isEmpty() ? "0ms" : String.join(" ", parts);
    }

}
