package cz.trinera.anakon.data_importer.common.inject;

import com.google.inject.Guice;
import com.google.inject.Injector;

public class Dependencies {

    public static Injector createInjector() {
        return Guice.createInjector(

        );
    }

}
