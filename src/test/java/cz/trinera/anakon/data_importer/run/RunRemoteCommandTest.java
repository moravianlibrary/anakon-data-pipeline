package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.AnakonCli;
import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class RunRemoteCommandTest {

    @Test
    void call() {
        CommandLine cmd = TestCommandFactory.create(AnakonCli.class);

        //for (String profile: List.of("anl", "aut", "cnb", "czt01", "mzk01", "mzk03", "nak", "nkc", "sbp01", "sck", "skc", "vut")) {
        //    System.out.println("Profile: " + profile);

            int exitCode = cmd.execute(
                    "run", "remote",
                    "@profiles/full/" + "sbp01" + ".prof",
                    "-o", "./data/dev/",
                    "--config", "src/main/resources/config.properties",
                    "--days-ago", "6"
            );

            assertThat(exitCode).isEqualTo(CommandLine.ExitCode.OK);
        //}
    }
}