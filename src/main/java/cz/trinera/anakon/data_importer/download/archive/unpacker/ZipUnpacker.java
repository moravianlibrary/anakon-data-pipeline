package cz.trinera.anakon.data_importer.download.archive.unpacker;

import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ZipUnpacker implements ArchiveUnpacker {

    @Override
    public void unpack(Path sourcePath, Path outputDir) throws IOException {
        try (InputStream fileInputStream = Files.newInputStream(sourcePath);
             InputStream inputStream = new BufferedInputStream(fileInputStream)) {

            unpackStream(inputStream, outputDir);
        }
    }

    private void unpackStream(InputStream inputStream, Path outputDir) throws IOException {
        try (ZipArchiveInputStream zipStream = new ZipArchiveInputStream(inputStream)) {
            unpackZip(zipStream, outputDir);
        }
    }

    private void unpackZip(ZipArchiveInputStream zipInputStream, Path outputDir) throws IOException {
        ArchiveEntry entry;
        while ((entry = zipInputStream.getNextEntry()) != null) {
            Path targetFile = resolveAndValidatePath(outputDir, entry.getName());

            if (entry.isDirectory()) {
                Files.createDirectories(targetFile);
            } else {
                Files.createDirectories(targetFile.getParent());
                Files.copy(zipInputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

}
