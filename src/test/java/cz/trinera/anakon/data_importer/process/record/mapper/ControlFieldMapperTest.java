package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ControlFieldMapperTest {

    private final ControlFieldMapper mapper = new ControlFieldMapper();

    @Test
    void map_prefixesTagWithCf() {
        ControlField result = mapper.map(MarcField.builder().tag("001").value("sk001").build(), new Issues()).orElseThrow();
        assertThat(result.tag()).isEqualTo("cf_001");
    }

    @Test
    void map_valuePreserved() {
        ControlField result = mapper.map(MarcField.builder().tag("003").value("CZ-PrNK").build(), new Issues()).orElseThrow();
        assertThat(result.value()).isEqualTo("CZ-PrNK");
    }

    @Test
    void map_invalidTag_returnsEmptyAndAddsIssue() {
        Issues issues = new Issues();
        Optional<ControlField> result = mapper.map(MarcField.builder().tag("0-1").value("abc").build(), issues);
        assertThat(result).isEmpty();
        assertThat(issues.getIssues()).hasSize(1);
        assertThat(issues.getIssues().get(0).code()).isEqualTo(IssueType.INVALID_TAG.name());
    }

}
