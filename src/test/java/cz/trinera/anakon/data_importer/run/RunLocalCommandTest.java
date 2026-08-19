package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.TestCommandFactory;
import cz.trinera.anakon.data_importer.index.ElasticsearchAdminClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static picocli.CommandLine.ExitCode;

@Testcontainers(disabledWithoutDocker = true)
class RunLocalCommandTest {

    @Container
    static ElasticsearchContainer elastic = new ElasticsearchContainer(
            "docker.elastic.co/elasticsearch/elasticsearch:8.12.2")
            .withEnv("xpack.security.enabled", "false");

    static ElasticsearchAdminClient adminClient;

    @TempDir
    Path inputDir;

    @TempDir
    Path outputDir;

    @BeforeAll
    static void setup() throws IOException {
        adminClient = new ElasticsearchAdminClient(elastic.getHost(), elastic.getMappedPort(9200));
        adminClient.createIndex("anakon_test", Files.readString(Path.of("index-settings.json")));
    }

    @Test
    void call_deletesInputFileAfterSplit() throws IOException {
        Path configFile = writeConfigFile(outputDir);
        Path inputFile = Files.copy(Path.of("src/test/resources/marc/xml/aut_ch.xml"), inputDir.resolve("aut_ch.xml"));

        CommandLine cmd = TestCommandFactory.create(RunCommand.class);
        int exitCode = cmd.execute(
                "--library", "opendata",
                "--base", "AUT",
                "--file", inputFile.toString(),
                "--output", outputDir.toString(),
                "--config", configFile.toString(),
                "local"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(inputFile).doesNotExist();
    }

    @Test
    void call_deletesSplitAndProcessedFilesAfterIndexing() throws IOException {
        Path configFile = writeConfigFile(outputDir);
        Path inputFile = Files.copy(Path.of("src/test/resources/marc/xml/aut_ch.xml"), inputDir.resolve("aut_ch.xml"));

        Path splitPath = outputDir.resolve("split/AUT");
        Path processedPath = outputDir.resolve("processed/AUT");

        CommandLine cmd = TestCommandFactory.create(RunCommand.class);
        cmd.execute(
                "--library", "opendata",
                "--base", "AUT",
                "--file", inputFile.toString(),
                "--output", outputDir.toString(),
                "--config", configFile.toString(),
                "local"
        );

        assertThat(splitPath).doesNotExist();
        assertThat(processedPath).doesNotExist();
    }

    @Test
    void call_givenRelativeFilePath_resolvesItAgainstTheWorkingDirectory() throws IOException {
        Path configFile = writeConfigFile(outputDir);
        Path inputFile = Files.copy(Path.of("src/test/resources/marc/xml/aut_ch.xml"), inputDir.resolve("aut_ch.xml"));
        Path relativeInput = Path.of("").toAbsolutePath().relativize(inputFile);

        CommandLine cmd = TestCommandFactory.create(RunCommand.class);
        int exitCode = cmd.execute(
                "--library", "opendata",
                "--base", "AUT",
                "--file", relativeInput.toString(),
                "--output", outputDir.toString(),
                "--config", configFile.toString(),
                "local"
        );

        assertThat(relativeInput.isAbsolute()).isFalse();
        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(inputFile).doesNotExist();
    }

    @Test
    void call_givenFileWithoutRecords_finishesWithoutError() throws IOException {
        Path configFile = writeConfigFile(outputDir);
        Path inputFile = Files.copy(Path.of("src/test/resources/marc/xml/no-records.xml"), inputDir.resolve("no-records.xml"));

        CommandLine cmd = TestCommandFactory.create(RunCommand.class);
        int exitCode = cmd.execute(
                "--library", "opendata",
                "--base", "AUT",
                "--file", inputFile.toString(),
                "--output", outputDir.toString(),
                "--config", configFile.toString(),
                "local"
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
    }

    private Path writeConfigFile(Path dir) throws IOException {
        Path configFile = dir.resolve("config.properties");
        Files.writeString(configFile, """
                es.host=%s
                es.port=%d
                es.scheme=http
                es.username=elastic
                es.password=test
                es.index=anakon_test
                es.batchSize=1000
                """.formatted(elastic.getHost(), elastic.getMappedPort(9200)));
        return configFile;
    }
}
