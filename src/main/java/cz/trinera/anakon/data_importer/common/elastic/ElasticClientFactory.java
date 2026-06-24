package cz.trinera.anakon.data_importer.common.elastic;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.google.inject.Singleton;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;

import java.io.IOException;
import java.util.Properties;

@Singleton
public class ElasticClientFactory {

    public ElasticsearchClient createClient(Properties properties) throws IOException {
        String host = properties.getProperty("es.host", "localhost");
        int port = Integer.parseInt(properties.getProperty("es.port", "9200"));
        String scheme = properties.getProperty("es.scheme", "http");

        // Note: Add authentication here if your properties file contains credentials
        RestClient restClient = RestClient.builder(new HttpHost(host, port, scheme)).build();

        ElasticsearchTransport transport = new RestClientTransport(
                restClient, new JacksonJsonpMapper()
        );

        return new ElasticsearchClient(transport);
    }

}
