package cz.trinera.anakon.data_importer.download;

import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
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

    @Option(names = {"-u", "--url"}, required = true, description = "Url to download")
    private URI url;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputDir;

    @Inject
    private Downloader downloader;

    @Inject
    private ArchiveUnpackers unpackers;

    @Override
    public Integer call() throws IOException, InterruptedException {
        log.info("Downloading...");

        Path downloadedArchive = downloader.downloadFile(url, outputDir.resolve(getFilename(url)));

        ArchiveUnpacker unpacker = unpackers.resolveUnpacker(downloadedArchive);
        unpacker.unpack(downloadedArchive, outputDir);

        return ExitCode.OK;
    }

    private String getFilename(URI uri) {
        return Paths.get(uri.getPath()).getFileName().toString();
    }
}

