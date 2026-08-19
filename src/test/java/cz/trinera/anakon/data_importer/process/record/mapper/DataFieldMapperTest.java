package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DataFieldMapperTest {

    private final DataFieldMapper mapper = new DataFieldMapper();

    @Test
    void map_prefixesTagWithDf() {
        DataField result = mapper.map(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build(), new Issues()).orElseThrow();
        assertThat(result.tag()).isEqualTo("df_245");
    }

    @Test
    void map_nonSpaceIndicators_preservedAsCharacter() {
        DataField result = mapper.map(MarcField.builder().tag("100").indicator("1 ").subfield("a", "Author").build(), new Issues()).orElseThrow();
        assertThat(result.ind1()).isEqualTo('1');
        assertThat(result.ind2()).isNull();
    }

    @Test
    void map_spaceIndicators_mappedToNull() {
        DataField result = mapper.map(MarcField.builder().tag("245").indicator("  ").subfield("a", "Title").build(), new Issues()).orElseThrow();
        assertThat(result.ind1()).isNull();
        assertThat(result.ind2()).isNull();
    }

    @Test
    void map_shortIndicator_nullIndicatorForMissingIndex_issueAdded() {
        Issues issues = new Issues();
        DataField result = mapper.map(MarcField.builder().tag("245").indicator("1").subfield("a", "Title").build(), issues).orElseThrow();
        assertThat(result.ind1()).isEqualTo('1');
        assertThat(result.ind2()).isNull();
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.INVALID_INDICATOR.name()));
    }

    @Test
    void map_longIndicator_issueAdded() {
        Issues issues = new Issues();
        mapper.map(MarcField.builder().tag("245").indicator("10X").subfield("a", "Title").build(), issues).orElseThrow();
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.INVALID_INDICATOR.name()));
    }

    @Test
    void map_multipleSubfields_allMapped() {
        DataField result = mapper.map(MarcField.builder()
                .tag("245").indicator("10")
                .subfield("a", "Title :")
                .subfield("b", "subtitle")
                .build(), new Issues()).orElseThrow();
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
                .build(), new Issues()).orElseThrow();
        assertThat(result.allSubfields()).isEqualTo("Title : subtitle");
    }

    @Test
    void map_blankSubfieldCode_subfieldDropped_issueAdded() {
        Issues issues = new Issues();
        DataField result = mapper.map(MarcField.builder()
                .tag("245").indicator("  ")
                .subfield(" ", "value")
                .build(), issues).orElseThrow();
        assertThat(result.subfields()).isEmpty();
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.SUBFIELD_IS_EMPTY.name()));
    }

    @Test
    void map_invalidTag_returnsEmptyAndAddsIssue() {
        Issues issues = new Issues();
        Optional<DataField> result = mapper.map(MarcField.builder().tag("2-5").indicator("10").subfield("a", "Title").build(), issues);
        assertThat(result).isEmpty();
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.INVALID_TAG.name()));
    }

}
