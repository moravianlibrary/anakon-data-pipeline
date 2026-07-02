package cz.trinera.anakon.data_importer.download.archive;

import org.apache.commons.compress.archivers.ArchiveException;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorInputStream;
import org.apache.commons.compress.compressors.CompressorStreamFactory;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class ArchiveDetector {

    public ArchiveFormat detectFormat(Path downloadedFile) throws IOException {
        try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(downloadedFile))) {
            return ArchiveFormat.fromExtension(detectFormat(inputStream));
        }
    }

    private String detectFormat(InputStream inputStream) {
        String compressor = detectCompressor(inputStream);

        if (compressor != null) {
            String innerArchive = detectInnerArchive(inputStream, compressor);
            return (innerArchive != null) ? innerArchive + "." + compressor : compressor;
        }

        return detectArchive(inputStream);
    }

    /**
     * Checks if the stream uses a known compression algorithm (e.g., "gz", "bzip2").
     */
    private String detectCompressor(InputStream inputStream) {
        try {
            return CompressorStreamFactory.detect(inputStream);
        } catch (CompressorException | IllegalArgumentException e) {
            return null; // Not compressed, or unknown compression
        }
    }

    /**
     * Unwraps a compressed stream to see if there is an archive hiding inside (e.g., "tar" inside "gz").
     */
    private String detectInnerArchive(InputStream inputStream, String compressorType) {
        try {
            CompressorInputStream compressorInputStream = new CompressorStreamFactory()
                    .createCompressorInputStream(compressorType, inputStream);
            InputStream bufferedInner = new BufferedInputStream(compressorInputStream);
            return detectArchive(bufferedInner);
        } catch (CompressorException e) {
            return null; // Failed to decompress
        }
    }

    /**
     * Checks if the stream is a known archive format (e.g., "zip", "tar").
     */
    private String detectArchive(InputStream inputStream) {
        try {
            return ArchiveStreamFactory.detect(inputStream);
        } catch (ArchiveException | IllegalArgumentException e) {
            return null;
        }
    }
}
