package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.file.FileUtils;
import cz.trinera.anakon.data_importer.common.time.FlexibleDateConverter;
import cz.trinera.anakon.data_importer.download.Downloader;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.process.Processor;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;
import static picocli.CommandLine.Model.CommandSpec;

@Slf4j
@Command(name = "remote",
        description = "Run a pipeline of commands from a remote server.",
        mixinStandardHelpOptions = true,
        subcommands = {
                RunRemoteAlephCommand.class,
        })
public class RunRemoteCommand implements Callable<Integer> {

    @ParentCommand
    public RunCommand parent;

    @Option(names = {"-u", "--url"}, required = true, description = "The target URL to download. Can contain '{}' to be replaced by the date.", scope = ScopeType.INHERIT)
    public String url;

    @Option(names = {"-d", "--date", "--from", "--days-ago"},
            description = "Export date. Can be 'today', 'yesterday', 'N' (days ago), or 'yyyy-MM-dd'",
            converter = FlexibleDateConverter.class)
    public LocalDate fromDate = LocalDate.now();

    @Option(names = {"-df", "--format"}, defaultValue = "yyyyMMdd",
            description = "The date format to use if a relative date is provided. Default: ${DEFAULT-VALUE}")
    private String format;

    @Option(names = {"--skip-download"}, defaultValue = "false", description = "Skip the download")
    public boolean skipDownload;

    @Spec
    CommandSpec spec; // Injecting the CommandSpec allows us to throw proper Picocli validation errors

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
    public Integer call() throws Exception {
        try (AutoCloseable ignored = parent.mdcContext()) {
            log.info("[*] Starting remote run for {}/{} (runId={})", parent.library, parent.base, parent.runId);

            if (url.contains("{}")) {
                url = fillInDate(url, format);
                log.info("[*] Modified url to: " + url);
            }

            Path downloadDirectory = parent.scopedPath("download");
            Path unpackDirectory = parent.scopedPath("download");
            Path splitPath = parent.scopedPath("split");
            Path processedPath = parent.scopedPath("processed");
            cleanDirectoriesBeforeRun(downloadDirectory, unpackDirectory, splitPath, processedPath);

            try {
                if (!skipDownload) {
                    log.info("[*] Downloading to: " + downloadDirectory);
                    Path downloadedFile = downloader.downloadFile(URI.create(url), downloadDirectory);

                    if (Files.size(downloadedFile) == 0) {
                        log.info("[*] Downloaded file is empty, nothing to process");
                        return ExitCode.OK;
                    }

                    log.info("[*] Unpacking " + downloadedFile + " to: " + unpackDirectory);
                    ArchiveUnpacker unpacker = unpackers.resolveUnpacker(downloadedFile);
                    unpacker.unpack(downloadedFile, unpackDirectory);

                    Files.delete(downloadedFile);
                    FileUtils.deleteAllExcept(unpackDirectory, parent.pathToFile, parent.pathToDeleteFile);
                }

                parent.runInDirectory(unpackDirectory, splitPath, processedPath);
            } finally {
                cleanDirectoriesAfterRun(downloadDirectory, splitPath, processedPath);
            }

            log.info("[+] Finished remote run for {}/{} (runId={})", parent.library, parent.base, parent.runId);
            return ExitCode.OK;
        }
    }

    private String fillInDate(String url, String format) {
        if (fromDate == null) {
            throw new ParameterException(spec.commandLine(), "Error: The '--date' option is required because the provided '--url' contains a '{}' placeholder.");
        }

        String resolvedDate = DateTimeFormatter.ofPattern(format).format(fromDate);
        return url.replace("{}", resolvedDate);
    }

    private static void cleanDirectoriesAfterRun(Path downloadDirectory, Path splitPath, Path processedPath) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(downloadDirectory);
        FileUtils.deleteDirectory(splitPath);
        FileUtils.deleteDirectory(processedPath);
    }

    private static void cleanDirectoriesBeforeRun(Path downloadDirectory, Path unpackDirectory, Path splitPath, Path processedPath) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(downloadDirectory);
        FileUtils.deleteDirectory(unpackDirectory);
        FileUtils.deleteDirectory(splitPath);
        FileUtils.deleteDirectory(processedPath);
    }
}
