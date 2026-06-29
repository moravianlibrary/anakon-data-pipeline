package cz.trinera.anakon.data_importer.process.record;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.ProcessResult;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import cz.trinera.anakon.data_importer.process.record.mapper.*;
import cz.trinera.anakon.data_importer.process.record.validate.*;
import cz.trinera.anakon.data_importer.process.record.writer.JsonWriter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RecordProcessorTest {

    @TempDir
    Path outputDir;

    private final Clock clock = Clock.fixed(Instant.parse("2026-06-23T12:30:00Z"), ZoneId.of("UTC"));
    private final JsonWriter jsonWriter = new JsonWriter();
    private final RecordProcessor processor = new RecordProcessor(
            new RecordValidator(new FieldValidator(new ControlFieldValidator(), new DataFieldValidator())),
            new RecordMapper(new FieldMapper(new ControlFieldMapper(), new DataFieldMapper()), clock),
            jsonWriter
    );

    @AfterEach
    void closeWriter() throws Exception {
        jsonWriter.close();
    }

    private ProcessContext context(Path sourceFile) {
        return new ProcessContext("LIB", "BASE", outputDir, sourceFile, outputDir, Set.of());
    }

    @Test
    void record_validRecord_returnsOneProcessedWithNoFailures() {
        MarcRecord marcRecord = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .addField(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build())
                .buildRecord();

        ProcessResult result = processor.record(marcRecord, context(outputDir.resolve("file.m21")));

        assertThat(result.processedRecords()).isEqualTo(1);
        assertThat(result.failedFields()).isZero();
    }

    @Test
    void record_validRecord_writesJsonlFile() throws Exception {
        MarcRecord marcRecord = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .buildRecord();

        processor.record(marcRecord, context(outputDir.resolve("file.m21")));
        jsonWriter.close();

        Path jsonl = outputDir.resolve("file.m21.jsonl");
        assertThat(jsonl).exists();
        String content = Files.readString(jsonl);
        assertThat(content).contains("\"LIB:BASE:sk001\"");
    }

    @Test
    void record_fieldThatFailsToMap_countsAsFailedField() {
        RecordProcessor processorWithFailure = new RecordProcessor(
                new RecordValidator(new FieldValidator(new ControlFieldValidator(), new DataFieldValidator())),
                new RecordMapper(new FieldMapper(new ControlFieldMapper(), new DataFieldMapper() {
                    @Override
                    public DataField map(MarcField marcField) {
                        throw new RuntimeException("mapping failure");
                    }
                }), clock),
                jsonWriter
        );

        MarcRecord marcRecord = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .addField(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build())
                .buildRecord();

        ProcessResult result = processorWithFailure.record(marcRecord, context(outputDir.resolve("file.m21")));

        assertThat(result.processedRecords()).isEqualTo(1);
        assertThat(result.failedFields()).isEqualTo(1);
    }

    @Test
    void record_recordWithValidationIssue_issueWrittenToJsonl() throws Exception {
        MarcRecord marcRecord = Marc.builder()
                .addField(MarcField.builder().tag("001").value("sk001").build())
                .addField(MarcField.builder().tag("245").indicator("!!").subfield("a", "Title").build())
                .buildRecord();

        processor.record(marcRecord, context(outputDir.resolve("file.m21")));
        jsonWriter.close();

        String content = Files.readString(outputDir.resolve("file.m21.jsonl"));
        assertThat(content).contains("INVALID_INDICATOR");
    }
}
