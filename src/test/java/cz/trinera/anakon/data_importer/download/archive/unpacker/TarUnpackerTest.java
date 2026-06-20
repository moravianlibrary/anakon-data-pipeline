package cz.trinera.anakon.data_importer.download.archive.unpacker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class TarUnpackerTest {

    private final TarUnpacker unpacker = new TarUnpacker();

    @TempDir
    Path tempOutputDir;

    @Test
    void unpack_givenValidTar_unpacksCorrectly() throws Exception {
        Path sourceZip = Paths.get("src/test/resources/archives/sample-1.tar");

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

    @Test
    void unpack_givenValidTarGz_unpacksCorrectly() throws Exception {
        Path sourceZip = Paths.get("src/test/resources/archives/sample-1.tar.gz");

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