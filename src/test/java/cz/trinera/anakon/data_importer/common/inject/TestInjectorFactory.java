package cz.trinera.anakon.data_importer.common.inject;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.util.Modules;

public class TestInjectorFactory {

    public static Injector createInjector() {
        return Guice.createInjector(
                Modules.override(InjectorFactory.productionModules()).with(testModules())
        );
    }

    public static com.google.inject.Module[] testModules() {
        return new Module[] {
                new TestTimeModule(),
        };
    }

}
