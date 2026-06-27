package cz.trinera.anakon.data_importer.index;

import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import static shadow.org.assertj.core.api.Assertions.assertThat;

class IndexCommandTest {

    @Test
    @Disabled
    void call() {
        CommandLine cmd = TestCommandFactory.create(IndexCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/aut_ch.xml_p1.m21.jsonl",
                "--config", "src/test/resources/config.properties"
        );

        assertThat(exitCode).isEqualTo(0);
    }

}