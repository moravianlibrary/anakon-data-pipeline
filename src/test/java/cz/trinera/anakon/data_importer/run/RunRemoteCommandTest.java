package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.AnakonCli;
import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import static org.assertj.core.api.Assertions.assertThat;

class RunRemoteCommandTest {

    @Test
    @Disabled
    void call() {
        CommandLine cmd = TestCommandFactory.create(AnakonCli.class);

        int exitCode = cmd.execute(
                "run", "remote",
                    "@profiles/full/sbp01.prof",
                    "-o", "./data/dev/",
                    "--config", "src/main/resources/config.properties",
                    "--days-ago", "5"
        );

        assertThat(exitCode).isEqualTo(CommandLine.ExitCode.OK);
    }
}