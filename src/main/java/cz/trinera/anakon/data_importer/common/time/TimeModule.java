package cz.trinera.anakon.data_importer.common.time;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;

import java.time.Clock;

public class TimeModule extends AbstractModule {

    @Provides
    @Singleton
    public Clock provideClock() {
        return Clock.systemDefaultZone();
    }

}
