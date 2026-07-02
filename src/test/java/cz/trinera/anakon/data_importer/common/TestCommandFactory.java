package cz.trinera.anakon.data_importer.common;

import cz.trinera.anakon.data_importer.common.inject.GuiceCliFactory;
import cz.trinera.anakon.data_importer.common.inject.TestInjectorFactory;
import picocli.CommandLine;

public class TestCommandFactory {

    public static CommandLine create(Class<?> command) {
        GuiceCliFactory guiceCliFactory = new GuiceCliFactory(TestInjectorFactory.createInjector());
        CommandLine commandLine = new CommandLine(command, guiceCliFactory);
        commandLine.setOverwrittenOptionsAllowed(true);
        return commandLine;
    }

}
