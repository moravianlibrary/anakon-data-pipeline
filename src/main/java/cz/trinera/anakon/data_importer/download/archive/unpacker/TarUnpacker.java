package cz.trinera.anakon.data_importer.download.archive.unpacker;

import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorStreamFactory;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class TarUnpacker implements ArchiveUnpacker {

    @Override
    public void unpack(Path sourcePath, Path outputDir) throws IOException {
        try (InputStream fileInputStream = Files.newInputStream(sourcePath);
             InputStream inputStream = new BufferedInputStream(fileInputStream)) {

            unpackStream(inputStream, outputDir);
        }
    }

    private void unpackStream(InputStream inputStream, Path outputDir) throws IOException {
        InputStream uncompressedStream = uncompressStream(inputStream);

        try (TarArchiveInputStream tarIn = new TarArchiveInputStream(uncompressedStream)) {
            unpackTar(outputDir, tarIn);
        }
    }

    private static InputStream uncompressStream(InputStream inputStream) {
        try {
            return new BufferedInputStream(new CompressorStreamFactory().createCompressorInputStream(inputStream));
        } catch (CompressorException e) {
            return inputStream;
        }
    }

    private void unpackTar(Path outputDir, TarArchiveInputStream tarInputStream) throws IOException {
        ArchiveEntry entry;
        while ((entry = tarInputStream.getNextEntry()) != null) {
            if (!tarInputStream.canReadEntryData(entry)) {
                continue;
            }

            Path targetFile = resolveAndValidatePath(outputDir, entry.getName());

            if (entry.isDirectory()) {
                Files.createDirectories(targetFile);
            } else {
                Files.createDirectories(targetFile.getParent());
                Files.copy(tarInputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

}
