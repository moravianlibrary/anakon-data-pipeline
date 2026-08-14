package cz.trinera.anakon.data_importer.split;

import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import cz.trinera.anakon.data_importer.common.marc.parser.BinaryMarcParser;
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

    BinaryMarcParser binaryMarcParser = new BinaryMarcParser();

    @Test
    void call_givenLargeXmlFile_splitsCorrectly() throws IOException {
        CommandLine cmd = TestCommandFactory.create(SplitCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/marc/xml/aut_ch.xml",
                "--output", tempOutputDir.toString(),
                "--records", "2"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(Files.list(tempOutputDir))
            .hasSize(2)
            .containsAnyOf(
                    tempOutputDir.resolve("aut_ch.xml_p1.m21"),
                    tempOutputDir.resolve("aut_ch.xml_p2.m21")
            );
        assertThat(binaryMarcParser.supports(tempOutputDir.resolve("aut_ch.xml_p1.m21")))
                .as("Binary Marc parser supports").isTrue();
    }

    @Test
    void call_givenLargeBinaryFile_splitsCorrectly() throws IOException {
        CommandLine cmd = TestCommandFactory.create(SplitCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/marc/iso/mzk11.iso",
                "--output", tempOutputDir.toString(),
                "--records", "2"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(Files.list(tempOutputDir))
                .hasSize(2)
                .containsAnyOf(
                        tempOutputDir.resolve("mzk11.iso_p1.m21"),
                        tempOutputDir.resolve("mzk11.iso_p2.m21")
                );
        assertThat(binaryMarcParser.supports(tempOutputDir.resolve("mzk11.iso_p1.m21")))
                .as("Binary Marc parser supports").isTrue();
    }

    @Test
    void call_givenFileWithoutRecords_writesNoParts() throws IOException {
        CommandLine cmd = TestCommandFactory.create(SplitCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/marc/xml/no-records.xml",
                "--output", tempOutputDir.toString(),
                "--records", "2"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(Files.list(tempOutputDir))
                .as("an empty part file would be rejected by every parser downstream")
                .isEmpty();
    }

    @Test
    void call_givenRecordsWithoutLeader_writesNoParts() throws IOException {
        CommandLine cmd = TestCommandFactory.create(SplitCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/marc/xml/no-leader.xml",
                "--output", tempOutputDir.toString(),
                "--records", "2"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(Files.list(tempOutputDir))
                .as("records without a leader are skipped by the parser, leaving nothing to write")
                .isEmpty();
    }

    @Test
    void call_givenFaultyBinaryFile_splitsCorrectly() throws IOException {
        CommandLine cmd = TestCommandFactory.create(SplitCommand.class);

        int exitCode = cmd.execute(
                "--input", "src/test/resources/marc/regression/sbp01-sbp000034239.iso",
                "--output", tempOutputDir.toString(),
                "--records", "100"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(Files.list(tempOutputDir))
                .hasSize(1)
                .containsAnyOf(
                        tempOutputDir.resolve("sbp01-sbp000034239.iso_p1.m21")
                );
    }

}