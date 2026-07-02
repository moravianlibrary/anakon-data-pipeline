package cz.trinera.anakon.data_importer.download.archive.unpacker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class GzipUnpackerTest {

    private final GzipUnpacker unpacker = new GzipUnpacker();

    @TempDir
    Path tempOutputDir;

    @Test
    void unpack_givenValidGzip_unpacksCorrectly() throws IOException {
        Path sourceZip = Paths.get("src/test/resources/archives/sample-1.webp.gz");

        unpacker.unpack(sourceZip, tempOutputDir);

        Path webpFile = tempOutputDir.resolve("sample-1.webp");
        assertThat(webpFile)
                .exists()
                .isRegularFile();
    }
}