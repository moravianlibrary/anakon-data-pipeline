package cz.trinera.anakon.data_importer.common.marc.parser;

import cz.trinera.anakon.data_importer.common.marc.parser.MarcParser;
import cz.trinera.anakon.data_importer.common.marc.parser.XmlMarcParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class XmlMarcParserTest {

    MarcParser parser = new XmlMarcParser();

    @ParameterizedTest
    @CsvSource({
            "src/test/resources/marc/xml/aut_ch.xml,true",
            "src/test/resources/marc/iso/mzk11.iso,false"
    })
    void supports(Path inputFile, boolean expected) {
        assertThat(parser.supports(inputFile)).isEqualTo(expected);
    }

}