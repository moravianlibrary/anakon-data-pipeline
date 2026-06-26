package cz.trinera.anakon.data_importer.legacy.infra.elastic;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Script;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem;
import co.elastic.clients.json.JsonData;
import co.elastic.clients.util.ObjectBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.legacy.Utils;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public class ElasticIndexer implements Closeable, Flushable {

    final long MAX_BULK_SIZE_BYTES = 5 * 1024 * 1024;  // 5MB limit (safe for bulk)

    private final ElasticsearchClient esClient;
    private final String indexName;
    private final Utils.SyncCounter counter;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final List<ElasticDocument> buffer = new ArrayList<>();
    private long batchByteSize = 0L;

    public ElasticIndexer(ElasticsearchClient esClient, String indexName, Utils.SyncCounter counter) {
        this.esClient = esClient;
        this.indexName = indexName;
        this.counter = counter;
    }

    public void indexDocument(ElasticDocument document) throws IOException {
        long documentByteSize = objectMapper.writeValueAsBytes(document).length;

        if (batchByteSize + documentByteSize >= MAX_BULK_SIZE_BYTES) {
            flush();
        }

        buffer.add(document);
        batchByteSize += documentByteSize;
    }

    @Override
    public void flush() throws IOException {
        String recordId = MDC.get("record");
        try (var _ = MDC.putCloseable("record", null)) {

            log.debug("Flushing batch of {} documents", buffer.size());

            if (!buffer.isEmpty()) {
                sendToElastic(buildUpdateRequest(buffer), buffer.size());
            }

            buffer.clear();
            batchByteSize = 0;

        } finally {
            MDC.put("record", recordId);
        }
    }

    private BulkRequest.Builder buildUpdateRequest(List<ElasticDocument> documents) {
        BulkRequest.Builder br = new BulkRequest.Builder();
        for (ElasticDocument document : documents) {
            br.operations(op -> op
                    .update(idx -> idx
                            .index(indexName)
                            .id(document.id())
                            .action(a -> a
                                    .script(getUpdateScript(document))
                                    .upsert(JsonData.of(document.fields()))
                            )
                    )
            );
        }
        return br;
    }

    private static Function<Script.Builder, ObjectBuilder<Script>> getUpdateScript(ElasticDocument document) {
        return s -> s.inline(i -> i
                .lang("painless")
                .source("""
                    if (ctx._source._data_hash == params._data_hash) {
                        ctx.op = 'none';
                    } else {
                        ctx._source = params;
                    }
                """)
                .params(document.toJsonDataMap())
        );
    }

    private void sendToElastic(BulkRequest.Builder br, int items) throws IOException {
        BulkResponse response = esClient.bulk(br.build());

        Map<String, Long> successCounts = response.items().stream()
                .filter(item -> item.error() == null && item.result() != null)
                .collect(Collectors.groupingBy(BulkResponseItem::result, Collectors.counting()));

        long errorCount = response.items().stream()
                .filter(item -> item.error() != null)
                .peek(item -> log.error("Error on document ID {}: {}", item.id(), item.error().reason()))
                .count();

        long created = successCounts.getOrDefault("created", 0L);
        long updated = successCounts.getOrDefault("updated", 0L);
        long deleted = successCounts.getOrDefault("deleted", 0L);
        counter.add(items, created, updated, deleted);

        if (errorCount > 0) {
            log.warn("Batch complete with {} errors out of {}. Created: {}, Updated: {}, Deleted: {}",
                    errorCount, items, created, updated, deleted);
        } else {
            log.debug("Elasticsearch flush complete for {} items. Created: {}, Updated: {}, Deleted: {}",
                    items, created, updated, deleted);
        }
    }

    @Override
    public void close() throws IOException {
        if (!buffer.isEmpty()) {
            flush();
        }
    }
}
