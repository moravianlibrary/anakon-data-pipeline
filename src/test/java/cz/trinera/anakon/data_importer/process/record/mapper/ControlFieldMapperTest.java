package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import static org.assertj.core.api.Assertions.assertThat;

class ControlFieldMapperTest {

    private final ControlFieldMapper mapper = new ControlFieldMapper();

    @Test
    void map_prefixesTagWithCf() {
        ControlField result = mapper.map(MarcField.builder().tag("001").value("sk001").build());
        assertThat(result.tag()).isEqualTo("cf_001");
    }

    @Test
    void map_valuePreserved() {
        ControlField result = mapper.map(MarcField.builder().tag("003").value("CZ-PrNK").build());
        assertThat(result.value()).isEqualTo("CZ-PrNK");
    }
}
