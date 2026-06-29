package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.delete.Deleter;
import cz.trinera.anakon.data_importer.download.Downloader;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.ProcessResult;
import cz.trinera.anakon.data_importer.process.Processor;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;
import static picocli.CommandLine.*;

@Slf4j
@Command(name = "run",
        description = "Run a pipeline of commands.",
        mixinStandardHelpOptions = true,
        subcommands = {
            RunLocalCommand.class,
            RunRemoteCommand.class,
        })
public class RunCommand implements Runnable {

    @Option(names = {"-l", "--library"}, required = true, description = "Library code", scope = ScopeType.INHERIT)
    public String library;

    @Option(names = {"-b", "--base"}, required = true, description = "Library base code", scope = ScopeType.INHERIT)
    public String base;

    @Option(names = {"-f", "--file"}, required = true, description = "Path to input file", scope = ScopeType.INHERIT)
    public Path pathToFile;

    @Option(names = {"--delete-file"}, description = "Path to delete file", scope = ScopeType.INHERIT)
    public Path pathToDeleteFile;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output", scope = ScopeType.INHERIT)
    public Path outputPath;

    @Option(names = {"-cf", "--control-fields"}, split = ",", description = "Additional control fields", scope = ScopeType.INHERIT)
    public Set<String> additionalControlFields = Set.of();

    @Option(names = {"-r", "--records"}, description = "Records per file", defaultValue = "1000", scope = ScopeType.INHERIT)
    public int recordsPerFile;

    public Properties config;

    @Option(names = {"-c", "--config"}, required = true, description = "Path to the config file", scope = ScopeType.INHERIT)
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

    @Inject
    private Deleter deleter;

    public void runInDirectory(Path inputDirectory, Path splitPath, Path processedPath) throws IOException {

        if (Files.size(inputDirectory.resolve(pathToFile)) == 0) {
            log.info("[*] Input file is empty, nothing to process");
            return;
        }

        log.info("[*] Splitting " + inputDirectory + " files to: " + splitPath);
        splitter.splitFile(inputDirectory.resolve(pathToFile), splitPath, recordsPerFile);

        ProcessContext context = new ProcessContext(
                library,
                base,
                splitPath,
                processedPath,
                processedPath,
                additionalControlFields
        );

        log.info("[*] Processing " + splitPath + " files to: " + processedPath);
        ProcessResult processResult = processor.processDirectory(splitPath, context);
        log.info("[+] Processing finished: " + processResult);

        log.info("[*] Indexing " + processedPath + " files to elastic");
        ElasticDiff totalChanges = indexer.indexDirectory(processedPath, config);
        log.info("[+] Finished with changes: " + totalChanges);

        if (processResult.hasErrors()) {
            log.warn("[!] Skipping delete: {} field mapping failures occurred during processing", processResult.failedFields());
        } else if (pathToDeleteFile != null) {
            log.info("[*] Deleting " + inputDirectory.resolve(pathToDeleteFile) + " file from elastic");
            totalChanges = deleter.deleteFile(inputDirectory.resolve(pathToDeleteFile), config);
            log.info("[+] Finished with changes: " + totalChanges);
        } else {
            log.info("[*] Deleting from elastic skipped");
        }
    }

    @Override
    public void run() {
        usage(this, System.out);
    }
}
