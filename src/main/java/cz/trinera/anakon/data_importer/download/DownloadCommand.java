package cz.trinera.anakon.data_importer.download;

import cz.trinera.anakon.data_importer.common.DryRunMixin;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "download",
        description = "Download form server.",
        mixinStandardHelpOptions = true)
public class DownloadCommand implements Callable<Integer> {

    @Mixin
    private DryRunMixin dryRunMixin;

    @Option(names = {"--url"}, required = true, description = "Url to download")
    private URI url;

    @Option(names = {"-o", "--output"}, description = "Directory for output")
    private Path output;

    @Inject
    Downloader downloader;

    @Inject
    ArchiveUnpackers unpackers;

    @Override
    public Integer call() throws Exception {
        log.info("Downloading...");

        Path downloadedArchive = downloader.downloadFile(url, output);

        ArchiveUnpacker unpacker = unpackers.resolveUnpacker(downloadedArchive);

        Path targetDirectory = Paths.get(output.toUri());
        unpacker.unpack(downloadedArchive, targetDirectory);

        return ExitCode.OK;
    }
}

