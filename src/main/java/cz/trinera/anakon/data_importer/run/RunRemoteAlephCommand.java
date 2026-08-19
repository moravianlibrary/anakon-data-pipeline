package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.file.FileUtils;
import cz.trinera.anakon.data_importer.common.time.FlexibleDateConverter;
import cz.trinera.anakon.data_importer.download.aleph.AlephDownloader;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "aleph",
        description = "Run a pipeline of commands from Aleph server.",
        mixinStandardHelpOptions = true)
public class RunRemoteAlephCommand implements Callable<Integer> {

    @ParentCommand
    public RunRemoteCommand parent;

    @Option(names = {"-d", "--date", "--from", "--days-ago"},
            description = "Harvest records changed since this date (the OAI 'from' parameter). Can be 'today', 'yesterday', 'N' (days ago), a weekday name such as 'sunday' (the most recent one), or an exact 'dd-MM-yyyy'. Default: today",
            converter = FlexibleDateConverter.class)
    LocalDate fromDate = LocalDate.now();

    @Inject
    private AlephDownloader alephDownloader;

    @Inject
    private ArchiveUnpackers unpackers;

    @Inject
    private Splitter splitter;

    @Override
    public Integer call() throws Exception {
        RunCommand rootParent = parent.parent;

        try (AutoCloseable ignored = rootParent.mdcContext()) {
            log.info("[*] Starting aleph run for {}/{} (runId={})", rootParent.library, rootParent.base, rootParent.runId);

            Path downloadDirectory = rootParent.scopedPath("download");
            Path splitDirectory = rootParent.scopedPath("split");
            Path processedPath = rootParent.scopedPath("processed");
            cleanDirectoriesBeforeRun(downloadDirectory, splitDirectory, processedPath);

            try {
                log.info("[*] Downloading setId " + rootParent.base + " to: " + downloadDirectory);
                List<Path> paths = alephDownloader.downloadFromDate(URI.create(parent.url), rootParent.base, fromDate.atStartOfDay(), downloadDirectory);

                log.info("[*] Splitting " + paths.size() + " files to: " + splitDirectory);
                for (Path path : paths) {
                    splitter.splitFile(path, splitDirectory, 5000);
                    Files.deleteIfExists(path);
                }

                ProcessContext context = new ProcessContext(
                        rootParent.library,
                        rootParent.base,
                        splitDirectory,
                        processedPath,
                        processedPath,
                        rootParent.additionalControlFields
                );

                rootParent.processAndIndex(splitDirectory, processedPath, context);
            } finally {
                cleanDirectoriesAfterRun(splitDirectory, processedPath, downloadDirectory);
            }

            log.info("[+] Finished aleph run for {}/{} (runId={})", rootParent.library, rootParent.base, rootParent.runId);
            return ExitCode.OK;
        }
    }

    private static void cleanDirectoriesAfterRun(Path splitDirectory, Path processedPath, Path downloadDirectory) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(splitDirectory);
        FileUtils.deleteDirectory(processedPath);
        FileUtils.deleteDirectory(downloadDirectory);
    }

    private static void cleanDirectoriesBeforeRun(Path downloadDirectory, Path splitDirectory, Path processedPath) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(downloadDirectory);
        FileUtils.deleteDirectory(splitDirectory);
        FileUtils.deleteDirectory(processedPath);
    }

}
