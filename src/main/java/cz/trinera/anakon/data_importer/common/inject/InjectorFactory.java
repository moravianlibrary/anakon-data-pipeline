package cz.trinera.anakon.data_importer.common.inject;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Module;
import cz.trinera.anakon.data_importer.common.http.HttpModule;
import cz.trinera.anakon.data_importer.common.marc.parser.ParserModule;
import cz.trinera.anakon.data_importer.common.time.TimeModule;

public class InjectorFactory {

    public static Injector createInjector() {
        return Guice.createInjector(productionModules());
    }

    public static Module[] productionModules() {
        return new Module[] {
                new HttpModule(),
                new TimeModule(),
                new ParserModule()
        };
    }

}
