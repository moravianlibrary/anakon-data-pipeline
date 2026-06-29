package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import java.nio.file.Path;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class FieldMapperTest {

    private final FieldMapper mapper = new FieldMapper(new ControlFieldMapper(), new DataFieldMapper());

    private final ProcessContext context = new ProcessContext(
            "LIB", "BASE", Path.of("source"), Path.of("source/file.m21"), Path.of("output"), Set.of()
    );

    @Test
    void map_controlField_routedToControlMapper() {
        Field result = mapper.map(MarcField.builder().tag("001").value("abc").build(), context);
        assertThat(result).isInstanceOf(ControlField.class);
        assertThat(result.tag()).isEqualTo("cf_001");
    }

    @Test
    void map_dataField_routedToDataMapper() {
        Field result = mapper.map(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build(), context);
        assertThat(result).isInstanceOf(DataField.class);
        assertThat(result.tag()).isEqualTo("df_245");
    }

    @Test
    void map_additionalControlField_routedToControlMapper() {
        ProcessContext contextWithExtra = new ProcessContext(
                "LIB", "BASE", Path.of("source"), Path.of("source/file.m21"), Path.of("output"), Set.of("OWN")
        );
        Field result = mapper.map(MarcField.builder().tag("OWN").indicator("  ").subfield("a", "val").build(), contextWithExtra);
        assertThat(result).isInstanceOf(ControlField.class);
    }

    @Test
    void map_fieldThatThrows_returnsNull() {
        FieldMapper mapperWithThrowingDelegate = new FieldMapper(new ControlFieldMapper(), new DataFieldMapper() {
            @Override
            public DataField map(MarcField marcField) {
                throw new RuntimeException("mapping failure");
            }
        });

        Field result = mapperWithThrowingDelegate.map(
                MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build(), context);
        assertThat(result).isNull();
    }
}
