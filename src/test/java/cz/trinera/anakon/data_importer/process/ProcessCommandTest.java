package cz.trinera.anakon.data_importer.process;

import au.com.origin.snapshots.Expect;
import au.com.origin.snapshots.junit5.SnapshotExtension;
import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@ExtendWith(SnapshotExtension.class)
class ProcessCommandTest {

    @TempDir
    Path tempOutputDir;

    // for snapshot testing
    private Expect expect;

    @Test
    void call() throws IOException {
        CommandLine cmd = TestCommandFactory.create(ProcessCommand.class);

        int exitCode = cmd.execute(
                "--library", "opendata",
                "--base", "AUT",
                "--input", "src/test/resources/marc/split/aut_ch.xml_p1.m21",
                "--output", tempOutputDir.toString()
        );

        assertThat(exitCode).isEqualTo(0);

        Path outputFile = tempOutputDir.resolve("aut_ch.xml_p1.m21.jsonl");
        assertThat(outputFile.toFile()).exists();

        String actualContent = Files.readString(outputFile);
        expect.toMatchSnapshot(actualContent);
    }
}