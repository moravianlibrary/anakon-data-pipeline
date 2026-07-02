package cz.trinera.anakon.data_importer.download.archive.unpacker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class ZipUnpackerTest {

    private final ZipUnpacker unpacker = new ZipUnpacker();

    @TempDir
    Path tempOutputDir;

    @Test
    void unpack_givenValidZip_unpacksCorrectly() throws IOException {
        Path sourceZip = Paths.get("src/test/resources/archives/sample-1.zip");

        unpacker.unpack(sourceZip, tempOutputDir);

        Path expectedFolder = tempOutputDir.resolve("sample-1");
        assertThat(expectedFolder)
                .exists()
                .isDirectory();

        Path webpFile = expectedFolder.resolve("sample-1.webp");
        assertThat(webpFile)
                .exists()
                .isRegularFile();
    }
}