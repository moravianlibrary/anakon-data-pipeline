package cz.trinera.anakon.data_importer.download.archive;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

class ArchiveDetectorTest {

    ArchiveDetector archiveDetector = new ArchiveDetector();

    @ParameterizedTest
    @CsvSource({
            "src/test/resources/archives/sample-1.webp.gz,GZIP",
            "src/test/resources/archives/sample-1.tar,TAR",
            "src/test/resources/archives/sample-1.tar.gz,TAR_GZ",
            "src/test/resources/archives/sample-1.zip,ZIP"
    })
    void detectFormat(String filePath, ArchiveFormat archiveFormat) throws IOException {
        Path testFile = Paths.get(filePath);

        ArchiveFormat actualFormat = archiveDetector.detectFormat(testFile);

        assertThat(actualFormat).isEqualTo(archiveFormat);
    }


}