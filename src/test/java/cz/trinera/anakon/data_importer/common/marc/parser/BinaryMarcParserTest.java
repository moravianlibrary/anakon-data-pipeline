package cz.trinera.anakon.data_importer.common.marc.parser;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class BinaryMarcParserTest {

    MarcParser parser = new BinaryMarcParser();

    @ParameterizedTest
    @CsvSource({
            "src/test/resources/marc/xml/aut_ch.xml,false",
            "src/test/resources/marc/iso/mzk11.iso,true"
    })
    void supports(Path inputFile, boolean expected) {
        assertThat(parser.supports(inputFile)).isEqualTo(expected);
    }

}