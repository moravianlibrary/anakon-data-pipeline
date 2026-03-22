package cz.trinera.anakon.data_importer.marc.indexer;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.Utils;
import cz.trinera.anakon.data_importer.infra.elastic.ElasticDocument;
import cz.trinera.anakon.data_importer.infra.elastic.ElasticIndexer;
import cz.trinera.anakon.data_importer.marc.mapper.MarcElasticMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.xbib.marc.MarcRecord;

@Slf4j
public class MarcRecordIndexer {

    private final MarcValidator validator;
    private final MarcElasticMapper mapper;
    private final ElasticIndexer indexer;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public MarcRecordIndexer(MarcValidator validator, MarcElasticMapper mapper, ElasticIndexer indexer) {
        this.validator = validator;
        this.mapper = mapper;
        this.indexer = indexer;
    }

    @SneakyThrows
    public void processRecord(MarcRecord record, String source) {
        try (var _ = MDC.putCloseable("record", Utils.extractRecordId(record))) {
            if (!validator.isValid(record)) {
                log.warn("Marc record is invalid: '{}'", objectMapper.writeValueAsString(record));
            }

            ElasticDocument document = mapper.toDocument(record, source);

            indexer.indexDocument(document);
        }
    }

}
