package cz.trinera.anakon.data_importer.process.record.mapper;

import com.google.common.hash.Hashing;
import com.google.inject.Inject;
import cz.trinera.anakon.data_importer.common.elastic.DocumentId;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.Metadata;
import cz.trinera.anakon.data_importer.process.record.domain.Record;
import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RecordMapper {

    private static final Pattern SPLIT_PART_PATTERN = Pattern.compile("_p(\\d+)\\.m21$");

    private final ControlFieldMapper controlFieldMapper;
    private final DataFieldMapper dataFieldMapper;
    private final Clock clock;

    public MappingResult map(MarcRecord marcRecord, ProcessContext context) {
        Set<String> additionalControlFields = context.additionalControlFields();

        String id = buildId(marcRecord, context);
        String leader = marcRecord.getRecordLabel().toString();
        Metadata metadata = mapMetadata(context);
        Issues issues = new Issues();

        Map<Boolean, List<MarcField>> partitioned = marcRecord.getFields().stream()
                .collect(Collectors.partitioningBy(f -> isControlField(f, additionalControlFields)));

        List<ControlField> controlFields = partitioned.get(true).stream()
                .flatMap(marcField -> controlFieldMapper.map(marcField, issues).stream())
                .toList();
        List<DataField> dataFields = partitioned.get(false).stream()
                .flatMap(marcField -> dataFieldMapper.map(marcField, issues).stream())
                .toList();

        int failedFields = marcRecord.getFields().size() - controlFields.size() - dataFields.size();
        return new MappingResult(new Record(id, leader, metadata, controlFields, dataFields, issues.getIssues()), failedFields);
    }

    private boolean isControlField(MarcField field, Set<String> additionalControlFields) {
        return field.isControl() || additionalControlFields.contains(field.getTag());
    }

    private String buildId(MarcRecord marcRecord, ProcessContext context) {
        MarcField idField = marcRecord.getFirst("001");

        if (idField != null) {
            return DocumentId.of(context.library(), context.base(), idField.getValue());
        }

        String part = parseSplitPart(context.sourceFile());
        String hash = hashFromFields(marcRecord);
        return DocumentId.of(context.library(), context.base(), part + ":" + hash);
    }

    private String parseSplitPart(Path sourceFile) {
        String filename = sourceFile.getFileName().toString();
        Matcher matcher = SPLIT_PART_PATTERN.matcher(filename);
        return matcher.find() ? "p" + matcher.group(1) : filename;
    }

    private String hashFromFields(MarcRecord marcRecord) {
        String content = marcRecord.getFields().stream()
                .sorted()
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

}
