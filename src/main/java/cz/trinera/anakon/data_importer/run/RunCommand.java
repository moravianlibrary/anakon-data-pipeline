package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.download.Downloader;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.Processor;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

import static picocli.CommandLine.Command;
import static picocli.CommandLine.Option;

@Slf4j
@Command(name = "run",
        description = "Run a pipeline of commands.",
        mixinStandardHelpOptions = true,
        subcommands = {

        })
public class RunCommand implements Runnable {

    @Option(names = {"-l", "--library"}, required = true, description = "Library code")
    private String library;

    @Option(names = {"-b", "--base"}, required = true, description = "Library base code")
    private String base;

    @Option(names = {"-u", "--url"}, required = true, description = "Url to download")
    private URI url;

    @Option(names = {"-f", "--file"}, required = true, description = "Path to input file")
    private Path pathToFile;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @Option(names = {"-cf", "--control-fields"}, split = ",", description = "Additional control fields")
    private Set<String> additionalControlFields = Set.of();

    @Option(names = {"-r", "--records"}, required = true, description = "Records per file")
    private int recordsPerFile;

    private Properties config;

    @Option(names = {"-c", "--config"}, description = "Path to the config file")
    public void setConfig(Path path) throws IOException {
        config = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            config.load(in);
        }
    }

    @Inject
    private Downloader downloader;

    @Inject
    private ArchiveUnpackers unpackers;

    @Inject
    private Splitter splitter;

    @Inject
    private Processor processor;

    @Inject
    private Indexer indexer;

    @Override
    @SneakyThrows
    public void run() {
        indexFileRemote();
    }


    private void indexFileLocal() throws IOException {
        splitter.splitFile(outputPath.resolve(pathToFile) ,outputPath.resolve("split/" + base), recordsPerFile);

        ProcessContext context = new ProcessContext(
                library,
                base,
                outputPath.resolve("split/" + base),
                outputPath.resolve("processed/" + base),
                additionalControlFields
        );

        processor.processDirectory(outputPath.resolve("split/" + base), context);

        indexer.indexDirectory(outputPath.resolve("processed/" + base), config);
    }

    private void indexFileRemote() throws IOException, InterruptedException {
        Path downloadDirectory = outputPath.resolve("download", base);
        Path unpackDirectory = outputPath.resolve("download", base);
        Path splitPath = outputPath.resolve("split/" + base);
        Path processedPath = outputPath.resolve("processed/" + base);

        Path downloadedFile = downloader.downloadFile(url, downloadDirectory);

        ArchiveUnpacker unpacker = unpackers.resolveUnpacker(downloadedFile);
        unpacker.unpack(downloadedFile, unpackDirectory);

        splitter.splitFile(unpackDirectory.resolve(pathToFile), splitPath, recordsPerFile);

        ProcessContext context = new ProcessContext(
                library,
                base,
                splitPath,
                processedPath,
                additionalControlFields
        );

        processor.processDirectory(splitPath, context);

        indexer.indexDirectory(processedPath, config);
    }

    private void indexAleph() {

    }

}
