package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import static org.assertj.core.api.Assertions.assertThat;

class DataFieldMapperTest {

    private final DataFieldMapper mapper = new DataFieldMapper();

    @Test
    void map_prefixesTagWithDf() {
        DataField result = mapper.map(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build());
        assertThat(result.tag()).isEqualTo("df_245");
    }

    @Test
    void map_nonSpaceIndicators_preservedAsCharacter() {
        DataField result = mapper.map(MarcField.builder().tag("100").indicator("1 ").subfield("a", "Author").build());
        assertThat(result.ind1()).isEqualTo('1');
        assertThat(result.ind2()).isNull();
    }

    @Test
    void map_spaceIndicators_mappedToNull() {
        DataField result = mapper.map(MarcField.builder().tag("245").indicator("  ").subfield("a", "Title").build());
        assertThat(result.ind1()).isNull();
        assertThat(result.ind2()).isNull();
    }

    @Test
    void map_multipleSubfields_allMapped() {
        DataField result = mapper.map(MarcField.builder()
                .tag("245").indicator("10")
                .subfield("a", "Title :")
                .subfield("b", "subtitle")
                .build());
        assertThat(result.subfields()).hasSize(2);
        assertThat(result.subfields().get(0).code()).isEqualTo("a");
        assertThat(result.subfields().get(0).value()).isEqualTo("Title :");
        assertThat(result.subfields().get(1).code()).isEqualTo("b");
        assertThat(result.subfields().get(1).value()).isEqualTo("subtitle");
    }

    @Test
    void map_allSubfields_containsMergeOfAllSubfieldValues() {
        DataField result = mapper.map(MarcField.builder()
                .tag("245").indicator("10")
                .subfield("a", "Title :")
                .subfield("b", "subtitle")
                .build());
        assertThat(result.allSubfields()).isEqualTo("Title :subtitle");
    }

    @Test
    void map_blankSubfieldCode_mappedToUnderscoreBlank() {
        DataField result = mapper.map(MarcField.builder()
                .tag("245").indicator("  ")
                .subfield(" ", "value")
                .build());
        assertThat(result.subfields().get(0).code()).isEqualTo("_blank");
    }
}
