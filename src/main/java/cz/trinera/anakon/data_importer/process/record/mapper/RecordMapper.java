package cz.trinera.anakon.data_importer.process.record.mapper;

import com.google.common.hash.Hashing;
import com.google.inject.Inject;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.Metadata;
import cz.trinera.anakon.data_importer.process.record.domain.Record;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RecordMapper {

    private final FieldMapper fieldMapper;
    private final Clock clock;

    public MappingResult map(MarcRecord marcRecord, Issues issues, ProcessContext context) {
        String id = buildId(marcRecord, context);
        String leader = marcRecord.getRecordLabel().toString();
        Metadata metadata = mapMetadata(context);

        int totalFields = marcRecord.getFields().size();
        List<Field> fields = mapFields(marcRecord.getFields(), context);
        int failedFields = totalFields - fields.size();

        return new MappingResult(new Record(id, leader, metadata, fields, issues.getIssues()), failedFields);
    }

    private String buildId(MarcRecord marcRecord, ProcessContext context) {
        MarcField idField = marcRecord.getFirst("001");

        String id = idField == null
                ? hashFromFields(marcRecord)
                : idField.getValue();

        return context.library() + ":" + context.base() + ":" + id;
    }

    private String hashFromFields(MarcRecord marcRecord) {
        String content = marcRecord.getFields().stream()
                .sorted()
                .limit(10)
                .map(MarcField::toString)
                .collect(Collectors.joining("|"));
        return Hashing.murmur3_32_fixed().hashString(content, StandardCharsets.UTF_8).toString();
    }

    private Metadata mapMetadata(ProcessContext context) {
        return new Metadata(
                context.library(),
                context.base(),
                context.sourcePath().getFileName().toString(),
                LocalDateTime.now(clock).toString()
        );
    }

    private List<Field> mapFields(Collection<MarcField> marcFields, ProcessContext context) {
        return marcFields.stream()
                .map(field -> fieldMapper.map(field, context))
                .filter(Objects::nonNull)
                .toList();
    }

}
