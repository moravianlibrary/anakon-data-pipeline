package cz.trinera.anakon.data_importer.common.elastic;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.TrustAllStrategy;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.ssl.SSLContextBuilder;
import org.elasticsearch.client.RestClient;

import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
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
        int batchSize = Integer.parseInt(properties.getProperty("es.batchSize", "1000"));
        String indexName = Objects.requireNonNull(properties.getProperty("es.index"));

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
