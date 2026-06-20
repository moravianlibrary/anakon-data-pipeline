package cz.trinera.anakon.data_importer.split;

import cz.trinera.anakon.data_importer.common.TestInjectorFactory;
import cz.trinera.anakon.data_importer.common.inject.GuiceCliFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static picocli.CommandLine.ExitCode;

class SplitCommandTest {

    @TempDir
    Path tempOutputDir;

    @Test
    void call_givenLargeFile_splitsCorrectly() throws IOException {
        CommandLine cmd = initCommandLine(SplitCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/aut_ch.xml",
                "--output", tempOutputDir.toString(),
                "--records", "100"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(Files.list(tempOutputDir))
                .hasSize(7)
                .containsAnyOf(
                        tempOutputDir.resolve("aut_ch.xml_p1.m21"),
                        tempOutputDir.resolve("aut_ch.xml_p7.m21")
                );
    }

    private static CommandLine initCommandLine(Class<?> command) {
        GuiceCliFactory guiceCliFactory = new GuiceCliFactory(TestInjectorFactory.createInjector());
        return new CommandLine(command, guiceCliFactory);
    }

}