package cz.trinera.anakon.data_importer.download;

import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = @Inject)
@Command(name = "download",
        description = "Download form server.",
        mixinStandardHelpOptions = true)
public class DownloadCommand implements Callable<Integer> {

    @Option(names = {"--url"}, required = true, description = "Url to download")
    private URI url;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path output;

    private final Downloader downloader;
    private final ArchiveUnpackers unpackers;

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

