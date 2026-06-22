package cz.trinera.anakon.data_importer.common;

import cz.trinera.anakon.data_importer.common.inject.GuiceCliFactory;
import picocli.CommandLine;

public class TestCommandFactory {

    public static CommandLine create(Class<?> command) {
        GuiceCliFactory guiceCliFactory = new GuiceCliFactory(TestInjectorFactory.createInjector());
        return new CommandLine(command, guiceCliFactory);
    }

}
