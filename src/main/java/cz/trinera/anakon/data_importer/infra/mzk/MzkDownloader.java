package cz.trinera.anakon.data_importer.infra.mzk;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;

@Slf4j
public class MzkDownloader {

    private final MzkHttpClient httpClient;

    public MzkDownloader(MzkHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public void downloadFull(Path outputDir, LocalDate date) throws IOException, URISyntaxException, InterruptedException {
        if (date == null) date = LocalDate.now();

        InputStream response = httpClient.downloadFull(date);

        ungzipFile(response, outputDir);
    }

    public void downloadUpdate(Path outputDir, LocalDate date) throws IOException, URISyntaxException, InterruptedException {
        if (date == null) date = LocalDate.now();
        log.info("Downloading data from {} to {}", date, outputDir);

        InputStream response = httpClient.downloadUpdate(date);

        ungzipFile(response, outputDir);
    }

    private void ungzipFile(InputStream inputStream, Path outputDir) throws IOException {
        try (BufferedInputStream bis = new BufferedInputStream(inputStream);
             GzipCompressorInputStream gzis = new GzipCompressorInputStream(bis);
             TarArchiveInputStream tais = new TarArchiveInputStream(gzis)) {

            TarArchiveEntry entry;
            while ((entry = tais.getNextEntry()) != null) {
                Path targetFile = outputDir.resolve(entry.getName()).normalize();

                if (entry.isDirectory()) {
                    Files.createDirectories(targetFile);
                } else {
                    Files.createDirectories(targetFile.getParent());
                    Files.copy(tais, targetFile, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

}
