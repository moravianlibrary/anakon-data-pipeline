package cz.trinera.anakon.data_importer.legacy.marc;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Slf4j
public class GzipManager {

    public void unpackGzip(InputStream inputStream, Path outputFile) throws IOException {
        try (BufferedInputStream bis = new BufferedInputStream(inputStream);
             GzipCompressorInputStream gzis = new GzipCompressorInputStream(bis)) {

            if (outputFile.getParent() != null) {
                Files.createDirectories(outputFile.getParent());
            }

            Files.copy(gzis, outputFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void unpackTarGzip(InputStream inputStream, Path outputDir) throws IOException {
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
