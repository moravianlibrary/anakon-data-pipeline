package cz.trinera.anakon.data_importer.common.elastic;

import co.elastic.clients.elasticsearch.core.BulkRequest;

import java.util.List;

@FunctionalInterface
public interface BulkRequestBuilder<T> {
    BulkRequest build(String indexName, List<T> batch);
}
