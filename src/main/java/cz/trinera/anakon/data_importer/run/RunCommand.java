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
import org.slf4j.MDC;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;
import static picocli.CommandLine.*;
import static picocli.CommandLine.Model.CommandSpec;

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

    @Option(names = {"-f", "--file"}, description = "Path to input file. Required by every mode except 'remote aleph', which harvests over OAI.", scope = ScopeType.INHERIT)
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

    /**
     * Unique per-process suffix so that two runs for the same base (e.g. a full and an
     * update run overlapping) never share a split/processed/download directory.
     */
    public final String runId = String.valueOf(ProcessHandle.current().pid());

    @Inject
    private Splitter splitter;

    @Inject
    private Processor processor;

    @Inject
    private Indexer indexer;

    @Inject
    private Deleter deleter;

    /** Scratch directory for this run, namespaced by base and runId to avoid collisions with other runs. */
    public Path scopedPath(String subdir) {
        return outputPath.resolve(subdir).resolve(base + "-" + runId);
    }

    public void requireFile(CommandSpec spec) {
        if (pathToFile == null) {
            throw new ParameterException(spec.commandLine(), "Missing required option: '--file=<pathToFile>'");
        }
    }

    /**
     * Tags every log line for the duration of this run with library/base/runId so that,
     * if two runs ever end up interleaved in the same log file, that's immediately visible.
     */
    public AutoCloseable mdcContext() {
        MDC.put("library", library);
        MDC.put("base", base);
        MDC.put("runId", runId);
        return () -> {
            MDC.remove("library");
            MDC.remove("base");
            MDC.remove("runId");
        };
    }

    public void runInDirectory(Path inputDirectory, Path inputFile, Path splitPath, Path processedPath) throws IOException {
        if (Files.size(inputFile) == 0) {
            log.info("[*] Input file is empty, nothing to process");
            return;
        }

        log.info("[*] Splitting " + inputDirectory + " files to: " + splitPath);
        splitter.splitFile(inputFile, splitPath, recordsPerFile);
        Files.deleteIfExists(inputFile);

        ProcessContext context = new ProcessContext(library, base, splitPath, processedPath, processedPath, additionalControlFields);
        processAndIndex(splitPath, processedPath, context);

        if (pathToDeleteFile != null) {
            log.info("[*] Deleting " + inputDirectory.resolve(pathToDeleteFile) + " file from elastic");
            ElasticDiff deleteChanges = deleter.deleteFile(inputDirectory.resolve(pathToDeleteFile), library, base, config);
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

        if (total == 0) {
            log.warn("[!] Nothing to process, the source file contained no records");
        }

        for (int i = 0; i < splitFiles.length; i++) {
            File splitFile = splitFiles[i];
            Path splitFilePath = splitFile.toPath();
            Path processedFilePath = processedPath.resolve(splitFile.getName() + ".jsonl");
            String part = String.format("%" + partWidth + "d/%d", i + 1, total);

            if (Files.size(splitFilePath) == 0) {
                log.warn("[!] {}  skipped  {} is empty, it contains no records", part, splitFilePath.getFileName());
                Files.deleteIfExists(splitFilePath);
                continue;
            }

            log.debug("[*] {}  process  {}", part, splitFilePath.getFileName());
            ProcessResult partResult = processor.processFile(splitFilePath, context);
            totalResult = totalResult.merge(partResult);
            Files.deleteIfExists(splitFilePath);

            log.debug("[*] {}  index    {}", part, processedFilePath.getFileName());
            ElasticDiff partChanges = indexer.indexFile(processedFilePath, config);
            totalChanges = totalChanges.merge(partChanges);
            Files.deleteIfExists(processedFilePath);

            if (partResult.hasErrors()) {
                log.warn("[!] {}  errors   {} field mapping failures", part, partResult.failedFields());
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
