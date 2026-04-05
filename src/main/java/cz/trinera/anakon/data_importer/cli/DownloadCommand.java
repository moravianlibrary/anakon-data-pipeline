package cz.trinera.anakon.data_importer.cli;

import cz.trinera.anakon.data_importer.infra.mzk.MzkDownloader;
import cz.trinera.anakon.data_importer.infra.mzk.MzkHttpClient;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.ExitCode;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

@Slf4j
@CommandLine.Command(name = "download",
        description = "Download a M21 change files from remote server.",
        mixinStandardHelpOptions = true)
public class DownloadCommand implements Callable<Integer> {

    @Option(names = {"--dry-run"}, description = "Dry run (simulate without writing files)")
    private boolean dryRun;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @ArgGroup(exclusive = true, heading = "Date selection (optional, defaults to today):%n")
    private DateOptions dateOptions;

    @Option(names = {"--full"}, description = "All changes until export date")
    public boolean isFull;

    @Override
    public Integer call() {
        log.info("Downloading to {}...", outputPath);

        MzkHttpClient httpClient = new MzkHttpClient();
        MzkDownloader mzkDownloader = new MzkDownloader(httpClient);

        try {
            if (isFull) {
                mzkDownloader.downloadFull(outputPath, dateOptions.getDate());
            } else {
                mzkDownloader.downloadUpdate(outputPath, dateOptions.getDate());
            }
        } catch (Exception e) {
            System.err.println(e.getMessage());
            return ExitCode.USAGE;
        }

        return ExitCode.OK;
    }
}
