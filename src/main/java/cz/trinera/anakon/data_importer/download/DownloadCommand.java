package cz.trinera.anakon.data_importer.download;

import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "download",
        description = "Download an archive from a server and unpack it.",
        mixinStandardHelpOptions = true)
public class DownloadCommand implements Callable<Integer> {

    @Option(names = {"-u", "--url"}, required = true, description = "Url of the archive to download (gzip, tar or zip)")
    private URI url;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory the archive is downloaded and unpacked into")
    private Path outputDir;

    @Inject
    private Downloader downloader;

    @Inject
    private ArchiveUnpackers unpackers;

    @Override
    public Integer call() throws IOException, InterruptedException {
        log.info("Downloading...");

        Path downloadedArchive = downloader.downloadFile(url, outputDir);

        ArchiveUnpacker unpacker = unpackers.resolveUnpacker(downloadedArchive);
        unpacker.unpack(downloadedArchive, outputDir);

        return ExitCode.OK;
    }
}

