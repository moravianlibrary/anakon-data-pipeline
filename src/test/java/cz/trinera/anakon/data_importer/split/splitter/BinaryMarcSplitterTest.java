package cz.trinera.anakon.data_importer.split.splitter;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class BinaryMarcSplitterTest {

    private BinaryMarcSplitter splitter = new BinaryMarcSplitter();

    @ParameterizedTest
    @CsvSource({
            "src/test/resources/aut_ch.xml,false",
            "src/test/resources/mzk11.iso,true"
    })
    void supports(Path inputFile, boolean expected) throws IOException {
        assertThat(splitter.supports(inputFile)).isEqualTo(expected);
    }
}