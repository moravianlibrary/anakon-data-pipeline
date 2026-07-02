package cz.trinera.anakon.data_importer.download.archive.unpacker;

import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class GzipUnpacker implements ArchiveUnpacker {

    @Override
    public void unpack(Path sourcePath, Path outputDir) throws IOException {
        String targetName = determineFilename(sourcePath);
        Path targetFile = resolveAndValidatePath(outputDir, targetName);

        try (InputStream fileStream = Files.newInputStream(sourcePath);
             InputStream inputStream = new BufferedInputStream(fileStream)) {

            unpackStream(inputStream, targetFile);
        }
    }

    private void unpackStream(InputStream inputStream, Path targetFile) throws IOException {
        try (GzipCompressorInputStream gzipStream = new GzipCompressorInputStream(inputStream)) {
            unpackGzip(gzipStream, targetFile);
        }
    }

    private static void unpackGzip(GzipCompressorInputStream gzipStream, Path targetFile) throws IOException {
        Files.createDirectories(targetFile.getParent());
        Files.copy(gzipStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String determineFilename(Path sourcePath) {
        String originalName = sourcePath.getFileName().toString();
        return originalName.toLowerCase().endsWith(".gz")
                ? originalName.substring(0, originalName.length() - 3)
                : originalName + ".unpacked";
    }

}
