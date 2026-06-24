package cz.trinera.anakon.data_importer.download.archive;

import java.io.IOException;
import java.nio.file.Path;

public interface ArchiveUnpacker {

    void unpack(Path archivePath, Path outputDir) throws IOException;

    /**
     * Resolves the entry path against the output directory and prevents "Zip Slip".
     */
    default Path resolveAndValidatePath(Path outputDir, String entryName) throws IOException {
        Path targetFile = outputDir.resolve(entryName).normalize();

        // Ensure the resolved path is still inside the intended output directory
        if (!targetFile.startsWith(outputDir.normalize())) {
            throw new IOException("Zip Slip vulnerability detected: invalid entry path " + entryName);
        }
        return targetFile;
    }

}
