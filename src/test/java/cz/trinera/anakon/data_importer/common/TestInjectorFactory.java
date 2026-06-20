package cz.trinera.anakon.data_importer.common;

import com.google.inject.Guice;
import com.google.inject.Injector;
import cz.trinera.anakon.data_importer.common.inject.InjectorFactory;

public class TestInjectorFactory {

    public static Injector createInjector() {
        return Guice.createInjector(InjectorFactory.productionModules());
    }

}
