package cz.trinera.anakon.data_importer.process.record;

import cz.trinera.anakon.data_importer.common.marc.InlineMarcRecordListener;
import cz.trinera.anakon.data_importer.process.record.domain.Record;
import cz.trinera.anakon.data_importer.process.record.mapper.RecordMapper;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import cz.trinera.anakon.data_importer.process.record.validate.Validator;
import cz.trinera.anakon.data_importer.process.record.writer.JsonWriter;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcRecord;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RecordProcessor implements InlineMarcRecordListener {

    private final Validator validator;
    private final RecordMapper mapper;
    private final JsonWriter jsonWriter;

    @Override
    @SneakyThrows(IOException.class)
    public void record(MarcRecord marcRecord) {
        log.info("Processing record {}", marcRecord);

        Issues issues = validator.validate(marcRecord);

        Record record = mapper.map(marcRecord, issues);

        jsonWriter.writeLine(record);
    }

}
