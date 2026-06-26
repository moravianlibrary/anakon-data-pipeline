package cz.trinera.anakon.data_importer.legacy.cli.download;

import cz.trinera.anakon.data_importer.legacy.infra.aleph.AlephHttpClient;
import cz.trinera.anakon.data_importer.legacy.marc.GzipManager;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "aleph",
        description = "Download form Aleph server.",
        mixinStandardHelpOptions = true)
public class DownloadAlephCommand implements Callable<Integer> {

    @Option(names = {"--dry-run"}, description = "Dry run (simulate without writing files)")
    private boolean dryRun;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @Option(names = {"-s", "--set"}, required = true, description = "Aleph set")
    public String setId;

    @Override
    public Integer call() throws URISyntaxException, IOException, InterruptedException {
        log.debug("Downloading to {}...", outputPath);

        AlephHttpClient httpConfig = new AlephHttpClient();
        GzipManager gzipManager = new GzipManager();

        gzipManager.unpackGzip(httpConfig.downloadFull(setId), outputPath);

        return ExitCode.OK;
    }
}
