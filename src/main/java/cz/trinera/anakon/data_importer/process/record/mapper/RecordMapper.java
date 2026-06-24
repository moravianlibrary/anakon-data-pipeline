package cz.trinera.anakon.data_importer.process.record.mapper;

import com.google.inject.Inject;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.Metadata;
import cz.trinera.anakon.data_importer.process.record.domain.Record;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RecordMapper {

    private final FieldMapper fieldMapper;
    private final ProcessContext context;
    private final Clock clock;

    public Record map(MarcRecord marcRecord, Issues issues) {
        String id = marcRecord.getFields("001").getFirst().getValue();
        String leader = marcRecord.getRecordLabel().toString();
        Metadata metadata = mapMetadata(context);
        List<Field> fields = mapFields(marcRecord.getFields());
        return new Record(id, leader, metadata, fields, issues.getIssues());
    }

    private Metadata mapMetadata(ProcessContext context) {
        return new Metadata(
                context.getLibrary(),
                context.getBase(),
                context.getSourceFile().getFileName().toString(),
                LocalDateTime.now(clock).toString()
        );
    }

    private List<Field> mapFields(List<MarcField> marcFields) {
        return marcFields.stream()
                .map(fieldMapper::map)
                .toList();
    }

}
