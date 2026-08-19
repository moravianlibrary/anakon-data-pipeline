package cz.trinera.anakon.data_importer.index;

import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.ExitCode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.Callable;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;
import static picocli.CommandLine.Command;
import static picocli.CommandLine.Option;

@Slf4j
@Command(name = "index",
        description = "Index a jsonl file into ElasticSearch.",
        mixinStandardHelpOptions = true)
public class IndexCommand implements Callable<Integer> {

    @Option(names = {"-i", "--input"}, required = true, description = "Path to input file/dir")
    private Path inputPath;

    private Properties config;

    @Option(names = {"-c", "--config"}, required = true, description = "Path to the config file")
    public void setConfig(Path path) throws IOException {
        config = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            config.load(in);
        }
    }

    @Inject
    Indexer indexer;

    @Override
    public Integer call() throws Exception {

        ElasticDiff totalChanges;

        if (Files.isDirectory(inputPath)) {
            totalChanges = indexer.indexDirectory(inputPath, config);
        } else {
            totalChanges = indexer.indexFile(inputPath, config);
        }

        log.debug("Total changes: {}", totalChanges);

        return ExitCode.OK;
    }

}
