package cz.trinera.anakon.data_importer.common.elastic;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;

@Slf4j
public class ElasticsearchService implements AutoCloseable {

    private final Properties properties;
    private final RestClient restClient;
    private final ElasticsearchTransport transport;
    private final ElasticsearchClient esClient;

    private final ElasticChangesCounter changesCounter = new ElasticChangesCounter();

    public ElasticsearchService(Properties properties) {
        this.properties = properties;

        String host = properties.getProperty("es.host", "localhost");
        int port = Integer.parseInt(properties.getProperty("es.port", "9200"));
        String scheme = properties.getProperty("es.scheme", "http");

        this.restClient = RestClient.builder(new HttpHost(host, port, scheme)).build();
        this.transport = new RestClientTransport(this.restClient, new JacksonJsonpMapper());
        this.esClient = new ElasticsearchClient(this.transport);
    }

    public <T> ElasticDiff batch(List<T> lines, BulkRequestBuilder<T> requestBuilder) throws IOException {
        int batchSize = Integer.parseInt(properties.getProperty("es.batchSize", "1000"));
        String indexName = properties.getProperty("es.index");

        ElasticDiff totalDiff = ElasticDiff.empty();

        for (int i = 0; i < lines.size(); i += batchSize) {
            int end = Math.min(lines.size(), i + batchSize);
            List<T> batch = lines.subList(i, end);

            BulkRequest bulkRequest = requestBuilder.build(indexName, batch);
            BulkResponse response = esClient.bulk(bulkRequest);

            ElasticDiff changes = changesCounter.calculateChange(response.items());
            log.debug("{} changes detected.", changes);

            totalDiff = totalDiff.merge(changes);
        }
        return totalDiff;
    }

    @Override
    public void close() throws IOException {
        // Closing transport also closes the underlying restClient,
        // but it is good practice to explicitly close both just in case.
        if (this.transport != null) {
            this.transport.close();
        }
        if (this.restClient != null) {
            this.restClient.close();
        }
        log.debug("Elasticsearch connections closed successfully.");
    }
}
