package cz.trinera.anakon.data_importer.process.record;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.ProcessResult;
import cz.trinera.anakon.data_importer.process.record.mapper.MappingResult;
import cz.trinera.anakon.data_importer.process.record.mapper.RecordMapper;
import cz.trinera.anakon.data_importer.process.record.writer.JsonWriter;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcRecord;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RecordProcessor {

    private final RecordMapper mapper;
    private final JsonWriter jsonWriter;

    @SneakyThrows(IOException.class)
    public ProcessResult record(MarcRecord marcRecord, ProcessContext context) {
        MappingResult result = mapper.map(marcRecord, context);
        jsonWriter.writeLine(result.record(), context);
        return new ProcessResult(result.failedFields());
    }

}
