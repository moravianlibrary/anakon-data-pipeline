package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static picocli.CommandLine.ExitCode;

class RunFileOptionTest {

    @TempDir
    Path tempDir;

    @Test
    void parseArgs_remoteAlephWithoutFile_isAccepted() throws IOException {
        CommandLine cmd = TestCommandFactory.create(RunCommand.class);

        assertThatCode(() -> cmd.parseArgs(
                "--library", "opendata",
                "--base", "NCK",
                "--output", tempDir.toString(),
                "--config", writeConfigFile().toString(),
                "remote",
                "--url", "https://aleph.nkp.cz",
                "aleph"
        )).doesNotThrowAnyException();
    }

    @Test
    void execute_localWithoutFile_failsWithUsageError() throws IOException {
        CommandLine cmd = TestCommandFactory.create(RunCommand.class);

        int exitCode = cmd.execute(
                "--library", "mzk",
                "--base", "MZK01",
                "--output", tempDir.toString(),
                "--config", writeConfigFile().toString(),
                "local"
        );

        assertThat(exitCode).isEqualTo(ExitCode.USAGE);
    }

    @Test
    void execute_remoteWithoutFile_failsWithUsageError() throws IOException {
        CommandLine cmd = TestCommandFactory.create(RunCommand.class);

        int exitCode = cmd.execute(
                "--library", "mzk",
                "--base", "MZK01",
                "--output", tempDir.toString(),
                "--config", writeConfigFile().toString(),
                "remote",
                "--url", "http://example.org/export.tar.gz"
        );

        assertThat(exitCode).isEqualTo(ExitCode.USAGE);
    }

    private Path writeConfigFile() throws IOException {
        Path configFile = tempDir.resolve("config.properties");
        Files.writeString(configFile, """
                es.host=localhost
                es.port=9200
                es.scheme=http
                es.username=elastic
                es.password=test
                es.index=anakon_test
                """);
        return configFile;
    }
}
