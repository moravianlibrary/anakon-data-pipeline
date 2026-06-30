package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import org.junit.jupiter.api.Test;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RecordMapperTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-06-23T12:30:00Z"), ZoneId.of("UTC"));
    private final RecordMapper mapper = new RecordMapper(new ControlFieldMapper(), new DataFieldMapper(), clock);

    private final ProcessContext context = new ProcessContext(
            "LIB", "BASE", Path.of("source"), Path.of("source/file.m21"), Path.of("output"), Set.of()
    );

    @Test
    void map_with001Field_buildsIdFromLibraryBaseAndControlValue() {
        MarcRecord record = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .buildRecord();

        MappingResult result = mapper.map(record, context);
        assertThat(result.record().id()).isEqualTo("LIB:BASE:sk001");
    }

    @Test
    void map_without001Field_buildsIdWithFallbackHash() {
        MarcRecord record = Marc.builder()
                .addField(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build())
                .buildRecord();

        MappingResult result = mapper.map(record, context);
        assertThat(result.record().id()).startsWith("LIB:BASE:");
        assertThat(result.record().id()).isNotEqualTo("LIB:BASE:");
    }

    @Test
    void map_allFieldsMappedSuccessfully_failedFieldsIsZero() {
        MarcRecord record = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .addField(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build())
                .buildRecord();

        MappingResult result = mapper.map(record, context);
        assertThat(result.failedFields()).isZero();
    }

    @Test
    void map_fieldWithInvalidTag_isCountedAsFailure() {
        RecordMapper mapperWithFailingDf = new RecordMapper(new ControlFieldMapper(), new DataFieldMapper() {
            @Override
            public Optional<DataField> map(MarcField marcField, Issues issues) {
                return Optional.empty();
            }
        }, clock);

        MarcRecord record = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .addField(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build())
                .buildRecord();

        MappingResult result = mapperWithFailingDf.map(record, context);
        assertThat(result.failedFields()).isEqualTo(1);
        assertThat(result.record().id()).isEqualTo("LIB:BASE:sk001");
    }

    @Test
    void map_metadataContainsLibraryAndBase() {
        MarcRecord record = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .buildRecord();

        MappingResult result = mapper.map(record, context);
        assertThat(result.record().metadata().library()).isEqualTo("LIB");
        assertThat(result.record().metadata().base()).isEqualTo("BASE");
    }

}
