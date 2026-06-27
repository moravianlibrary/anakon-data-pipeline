package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.AnakonCli;
import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RunRemoteCommandTest {

    @Test
    void call() {
        CommandLine cmd = TestCommandFactory.create(AnakonCli.class);

        for (String profile: List.of("adr", "anl", "aut", "cnb", "czt01", "mzk01", "mzk03", "nak", "nkc", "sbp01", "sck", "skc", "vut")) {
            System.out.println("Profile: " + profile);

            int exitCode = cmd.execute(
                    "run", "remote",
                    "@profiles/full/" + profile + ".prof",
                    "-o", "./data/dev/",
                    "--config", "src/main/resources/config.properties",
                    "--days-ago", "6"
            );

            assertThat(exitCode).isEqualTo(CommandLine.ExitCode.OK);
        }
    }
}