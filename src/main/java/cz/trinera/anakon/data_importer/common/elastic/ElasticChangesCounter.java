package cz.trinera.anakon.data_importer.common.elastic;

import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Slf4j
public class ElasticChangesCounter {

    public ElasticDiff calculateChange(List<BulkResponseItem> items) {
        long created = 0, updated = 0, deleted = 0, failed = 0;

        for (BulkResponseItem item : items) {
            if (item.error() != null) {
                failed++;
                log.error("Error on document ID {}: {}", item.id(), item.error().reason());
            } else if (item.result() != null) {
                switch (item.result()) {
                    case "created" -> created++;
                    case "updated" -> updated++;
                    case "deleted" -> deleted++;
                    case "not_found", "noop" -> {  }
                    default -> throw new UnsupportedOperationException("Unknown result " + item.result());
                }
            }
        }

        return new ElasticDiff(created, updated, deleted, failed);
    }

    public record ElasticDiff(long created, long updated, long deleted, long failed) {
        public boolean hasErrors() {
            return failed > 0;
        }

        public ElasticDiff merge(ElasticDiff other) {
            return new ElasticDiff(
                    this.created + other.created,
                    this.updated + other.updated,
                    this.deleted + other.deleted,
                    this.failed + other.failed
            );
        }

        public static ElasticDiff empty() {
            return new ElasticDiff(0, 0, 0, 0);
        }
    }

}
