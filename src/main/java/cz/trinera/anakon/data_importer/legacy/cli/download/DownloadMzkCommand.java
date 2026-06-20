package cz.trinera.anakon.data_importer.legacy.cli.download;

import cz.trinera.anakon.data_importer.legacy.cli.DateOptions;
import cz.trinera.anakon.data_importer.legacy.infra.mzk.MzkHttpClient;
import cz.trinera.anakon.data_importer.legacy.marc.GzipManager;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.ExitCode;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.Command;

@Slf4j
@Command(name = "mzk",
        description = "Download from MZK server.",
        mixinStandardHelpOptions = true)
public class DownloadMzkCommand implements Callable<Integer> {

    @Option(names = {"--dry-run"}, description = "Dry run (simulate without writing files)")
    private boolean dryRun;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @ArgGroup(exclusive = true, heading = "Date selection (optional, defaults to today):%n")
    private DateOptions dateOptions = new DateOptions();

    @Option(names = {"--full"}, description = "All changes until export date")
    public boolean isFull;

    @Override
    public Integer call() throws URISyntaxException, IOException, InterruptedException {
        log.info("Downloading to {}...", outputPath);

        MzkHttpClient httpClient = new MzkHttpClient();
        GzipManager gzipManager = new GzipManager();

        if (isFull) {
            gzipManager.unpackTarGzip(httpClient.downloadFull(dateOptions.getDate()), outputPath);
        } else {
            gzipManager.unpackTarGzip(httpClient.downloadUpdate(dateOptions.getDate()), outputPath);
        }

        return ExitCode.OK;
    }
}
