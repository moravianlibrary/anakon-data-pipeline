package cz.trinera.anakon.data_importer.common.inject;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;

import java.time.*;

public class TestTimeModule extends AbstractModule {

    @Provides
    @Singleton
    public Clock provideClock() {
        LocalDateTime fixedDateTime = LocalDateTime.of(
                LocalDate.of(2026, 6, 23),
                LocalTime.of(14, 30, 0)
        );
        ZoneId zoneId = ZoneId.of("Europe/Prague");
        Instant fixedInstant = fixedDateTime.atZone(zoneId).toInstant();
        return Clock.fixed(fixedInstant, zoneId);
    }

}
