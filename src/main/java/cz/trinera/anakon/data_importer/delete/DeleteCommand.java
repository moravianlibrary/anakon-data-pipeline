package cz.trinera.anakon.data_importer.delete;

import cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "delete",
        description = "Delete records listed by their 001 field from ElasticSearch.",
        mixinStandardHelpOptions = true)
public class DeleteCommand implements Callable<Integer> {

    @Option(names = {"-l", "--library"}, required = true, description = "Library the records belong to")
    private String library;

    @Option(names = {"-b", "--base"}, required = true, description = "Library base the records belong to")
    private String base;

    @Option(names = {"-i", "--input"}, required = true, description = "Path to a file/dir listing record 001 values, one per line")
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
    Deleter deleter;

    @Override
    public Integer call() throws Exception {

        ElasticChangesCounter.ElasticDiff totalChanges;

        if (Files.isDirectory(inputPath)) {
            totalChanges = deleter.deleteDirectory(inputPath, library, base, config);
        } else {
            totalChanges = deleter.deleteFile(inputPath, library, base, config);
        }

        log.info("Total changes: {}", totalChanges);

        return ExitCode.OK;
    }

}
