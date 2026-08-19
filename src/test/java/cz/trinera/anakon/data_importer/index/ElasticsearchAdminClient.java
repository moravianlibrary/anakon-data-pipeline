package cz.trinera.anakon.data_importer.index;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.HttpHost;
import org.apache.http.util.EntityUtils;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.RestClient;

import java.io.IOException;
import java.util.Map;

public class ElasticsearchAdminClient implements AutoCloseable {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ElasticsearchAdminClient(String host, int port) {
        this.restClient = RestClient.builder(new HttpHost(host, port, "http")).build();
    }

    public void createIndex(String index, String settingsJson) throws IOException {
        Request request = new Request("PUT", "/" + index);
        request.setJsonEntity(settingsJson);
        restClient.performRequest(request);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getDocumentSource(String index, String id) throws IOException {
        Request request = new Request("GET", "/" + index + "/_doc/" + id);
        String body = EntityUtils.toString(restClient.performRequest(request).getEntity());
        Map<String, Object> parsed = objectMapper.readValue(body, new TypeReference<>() {});
        return (Map<String, Object>) parsed.get("_source");
    }

    @Override
    public void close() throws IOException {
        restClient.close();
    }
}
