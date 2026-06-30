package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.file.FileSort;
import cz.trinera.anakon.data_importer.delete.Deleter;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.ProcessResult;
import cz.trinera.anakon.data_importer.process.Processor;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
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

    @Option(names = {"-r", "--records"}, description = "Records per file", defaultValue = "10000", scope = ScopeType.INHERIT)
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

        ProcessContext context = new ProcessContext(library, base, splitPath, processedPath, processedPath, additionalControlFields);
        processAndIndex(splitPath, processedPath, context);

        if (pathToDeleteFile != null) {
            log.info("[*] Deleting " + inputDirectory.resolve(pathToDeleteFile) + " file from elastic");
            ElasticDiff deleteChanges = deleter.deleteFile(inputDirectory.resolve(pathToDeleteFile), config);
            log.info("[+] Finished with changes: " + deleteChanges);
        } else {
            log.info("[*] Deleting from elastic skipped");
        }
    }

    ProcessResult processAndIndex(Path splitPath, Path processedPath, ProcessContext context) throws IOException {
        File[] splitFiles = FileSort.byNumericPrefix(splitPath);
        int total = splitFiles.length;
        int partWidth = String.valueOf(total).length();
        ProcessResult totalResult = ProcessResult.empty();
        ElasticDiff totalChanges = ElasticDiff.empty();

        log.info("[*] Processing {} parts", total);

        for (int i = 0; i < splitFiles.length; i++) {
            File splitFile = splitFiles[i];
            Path splitFilePath = splitFile.toPath();
            Path processedFilePath = processedPath.resolve(splitFile.getName() + ".jsonl");
            String part = String.format("%" + partWidth + "d/%d", i + 1, total);

            log.info("[*] {}  process  {}", part, splitFilePath.getFileName());
            ProcessResult partResult = processor.processFile(splitFilePath, context);
            totalResult = totalResult.merge(partResult);

            log.info("[*] {}  index    {}", part, processedFilePath.getFileName());
            ElasticDiff partChanges = indexer.indexFile(processedFilePath, config);
            totalChanges = totalChanges.merge(partChanges);

            if (partResult.hasErrors()) {
                log.warn("[!] {}  errors   {} field mapping failures", part, partResult.failedFields());
            } else {
                log.debug("[+] {}  clean    removing local files", part);
                Files.deleteIfExists(splitFilePath);
                Files.deleteIfExists(processedFilePath);
            }
        }

        log.info("[+] Processing finished: {}", totalResult);
        log.info("[+] Indexing finished with changes: {}", totalChanges);
        return totalResult;
    }

    @Override
    public void run() {
        usage(this, System.out);
    }
}
