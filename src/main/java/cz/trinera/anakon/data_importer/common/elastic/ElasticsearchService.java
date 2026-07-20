package cz.trinera.anakon.data_importer.common.elastic;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.NoHttpResponseException;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.TrustAllStrategy;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.ssl.SSLContextBuilder;
import org.elasticsearch.client.RestClient;

import cz.trinera.anakon.data_importer.common.file.DataSize;
import cz.trinera.anakon.data_importer.common.retry.Retrier;

import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;

@Slf4j
public class ElasticsearchService implements AutoCloseable {

    private static final int MAX_RETRIES = 3;
    private static final long RETRY_BASE_DELAY_MS = 1_000;
    private static final long MAX_RETRY_DELAY_MS = 30_000;

    private final long maxBulkSizeBytes;
    private final Retrier retrier = new Retrier(MAX_RETRIES, RETRY_BASE_DELAY_MS, MAX_RETRY_DELAY_MS);
    private final Properties properties;
    private final RestClient restClient;
    private final ElasticsearchTransport transport;
    private final ElasticsearchClient esClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ElasticChangesCounter changesCounter = new ElasticChangesCounter();

    public ElasticsearchService(Properties properties) {
        this.properties = properties;
        this.maxBulkSizeBytes = DataSize.parse(properties.getProperty("es.batchSize", "5MB")).toBytes();
        this.restClient = buildRestClient(properties);
        this.transport = new RestClientTransport(this.restClient, new JacksonJsonpMapper());
        this.esClient = new ElasticsearchClient(this.transport);
    }

    private RestClient buildRestClient(Properties props) {
        String host = Objects.requireNonNull(props.getProperty("es.host", "localhost"));
        int port = Integer.parseInt(props.getProperty("es.port", "9200"));
        String scheme = props.getProperty("es.scheme", "http");

        CredentialsProvider credentialsProvider = buildCredentialsProvider(props);

        return RestClient.builder(new HttpHost(host, port, scheme))
                .setHttpClientConfigCallback(httpClientBuilder -> httpClientBuilder
                        .setDefaultCredentialsProvider(credentialsProvider)
                        .setSSLContext(trustAllSslContext()) // Trusts all SSL certificates
                        .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE) // Ignores hostname mismatches
                )
                .build();
    }

    private CredentialsProvider buildCredentialsProvider(Properties props) {
        String username = Objects.requireNonNull(props.getProperty("es.username"));
        String password = Objects.requireNonNull(props.getProperty("es.password"));

        CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        credentialsProvider.setCredentials(
                AuthScope.ANY,
                new UsernamePasswordCredentials(username, password)
        );

        return credentialsProvider;
    }

    private SSLContext trustAllSslContext() {
        try {
            return SSLContextBuilder.create()
                    .loadTrustMaterial(new TrustAllStrategy())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to setup permissive SSL context", e);
        }
    }

    public <T> ElasticDiff batch(List<T> lines, BulkRequestBuilder<T> requestBuilder) throws IOException {
        String indexName = Objects.requireNonNull(properties.getProperty("es.index"));
        ElasticDiff totalDiff = ElasticDiff.empty();

        List<T> batch = new ArrayList<>();
        long batchByteSize = 0;
        for (T line : lines) {
            long documentByteSize = estimateDocumentSize(line, indexName);

            if (batchByteSize + documentByteSize >= maxBulkSizeBytes && !batch.isEmpty()) {
                ElasticDiff changes = getElasticDiff(requestBuilder, indexName, batch);

                totalDiff = totalDiff.merge(changes);

                batch.clear();
                batchByteSize = 0;
            }

            batch.add(line);
            batchByteSize += documentByteSize;
        }

        if (!batch.isEmpty()) {
            ElasticDiff changes = getElasticDiff(requestBuilder, indexName, batch);

            totalDiff = totalDiff.merge(changes);
        }

        return totalDiff;
    }

    private <T> int estimateDocumentSize(T line, String indexName) throws JsonProcessingException {
        // ES bulk API sends two newline-terminated lines per doc: action metadata + document body.
        // We know the index name; estimate 40 chars for the ID (format: library:base:001value).
        int header = ("{\"update\":{\"_index\":\"" + indexName + "\",\"_id\":\"" + "x".repeat(40) + "\"}}").length() + 2;
        int body = objectMapper.writeValueAsBytes(line).length;

        return header + body;
    }

    private <T> ElasticDiff getElasticDiff(BulkRequestBuilder<T> requestBuilder, String indexName, List<T> batch) throws IOException {
        BulkRequest bulkRequest = requestBuilder.build(indexName, batch);
        BulkResponse response = retrier.execute(() -> esClient.bulk(bulkRequest), this::isRetryable);

        ElasticDiff changes = changesCounter.calculateChange(response.items());
        log.debug("{} final changes detected.", changes);
        return changes;
    }

    private boolean isRetryable(IOException e) {
        return e instanceof SocketTimeoutException
                || e instanceof ConnectException
                || e instanceof NoHttpResponseException;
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
