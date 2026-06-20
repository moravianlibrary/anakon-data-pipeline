package cz.trinera.anakon.data_importer.legacy.marc.indexer;

import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticDocument;
import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticIndexer;
import cz.trinera.anakon.data_importer.legacy.marc.mapper.ControlFieldMapper;
import cz.trinera.anakon.data_importer.legacy.marc.mapper.DataFieldMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.time.Instant;
import java.util.Set;

@Slf4j
public class MarcRecordIndexer {

    private final String library;
    private final String base;

    private final Set<String> additionalControlFields;

    private final ControlFieldMapper controlFieldMapper;
    private final DataFieldMapper dataFieldMapper;

    private final ElasticIndexer indexer;

    public MarcRecordIndexer(String library, String base, Set<String> additionalControlFields, ElasticIndexer indexer) {
        this.library = library;
        this.base = base;
        this.additionalControlFields = additionalControlFields;
        this.indexer = indexer;

        this.controlFieldMapper = new ControlFieldMapper(additionalControlFields);
        this.dataFieldMapper = new DataFieldMapper();
    }

    @SneakyThrows
    public void processRecord(MarcRecord record, String source) {
        for (MarcField field : record.getFields()) {
            if (!field.isValid()) log.warn("Field {} is not valid", field);
        }

        ElasticDocument document = toDocument(record, source);
        indexer.indexDocument(document);
    }

    public ElasticDocument toDocument(MarcRecord record, String source) {
        String id = Utils.makeId(library, base, Utils.extractRecordId(record));

        ElasticDocument.Builder builder = new ElasticDocument.Builder(id)
                .addInfo("id", id)
                .addInfo("library", library)
                .addInfo("base", base)
                .addInfo("_import_source", source)
                .addInfo("_import_timestamp", Instant.now().toString())
                .addInfo("leader", record.getRecordLabel().toString());

        for (MarcField field : record.getFields()) {
            if (isControlField(field)) {
                controlFieldMapper.map(field, builder);
            } else {
                dataFieldMapper.map(field, builder);
            }
        }

        return builder.build();
    }

    private boolean isControlField(MarcField field) {
        return field.isControl() || additionalControlFields.contains(field.getTag());
    }

}
