package cz.trinera.anakon.data_importer.legacy.infra.elastic;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem;
import cz.trinera.anakon.data_importer.legacy.Utils;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpStatus;

import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
public class ElasticDeleter implements Closeable, Flushable {

    final long MAX_BULK_SIZE = 5000;

    private final ElasticsearchClient esClient;
    private final String indexName;
    private final Utils.SyncCounter counter;

    private final List<String> buffer = new ArrayList<>();
    private long batchByteSize = 0L;

    public ElasticDeleter(ElasticsearchClient esClient, String indexName, Utils.SyncCounter counter) {
        this.esClient = esClient;
        this.indexName = indexName;
        this.counter = counter;
    }

    public void deleteById(String id) throws IOException {
        if (batchByteSize >= MAX_BULK_SIZE) {
            flush();
        }

        buffer.add(id);
        batchByteSize += 1;
    }

    @Override
    public void flush() throws IOException {
        log.debug("Flushing batch of {} ids", buffer.size());

        if (!buffer.isEmpty()) {
            sendToElastic(buildDeleteRequest(buffer), buffer.size());
        }

        buffer.clear();
        batchByteSize = 0;
    }

    private BulkRequest.Builder buildDeleteRequest(List<String> ids) {
        BulkRequest.Builder br = new BulkRequest.Builder();
        for (String id : ids) {
            br.operations(op -> op
                    .delete(idx -> idx
                            .index(indexName)
                            .id(id)
                    )
            );
        }
        return br;
    }

    private void sendToElastic(BulkRequest.Builder br, int items) throws IOException {
        BulkResponse response = esClient.bulk(br.build());

        Map<String, Long> successCounts = response.items().stream()
                .filter(item -> item.error() == null && item.result() != null)
                .collect(Collectors.groupingBy(BulkResponseItem::result, Collectors.counting()));

        long errorCount = response.items().stream()
                .filter(item -> item.error() != null)
                .filter(item -> item.status() != HttpStatus.SC_NOT_FOUND)
                .peek(item -> log.error("Error on document ID {}: {}", item.id(), item.error().reason()))
                .count();

        long created = successCounts.getOrDefault("created", 0L);
        long updated = successCounts.getOrDefault("updated", 0L);
        long deleted = successCounts.getOrDefault("deleted", 0L);
        counter.add(items, created, updated, deleted);

        if (errorCount > 0) {
            log.warn("Batch complete with {} errors out of {}. Created: {}, Updated: {}, Deleted: {}",
                    errorCount, items, created, updated, deleted);
        }
    }

    @Override
    public void close() throws IOException {
        if (!buffer.isEmpty()) {
            flush();
        }
    }
}
