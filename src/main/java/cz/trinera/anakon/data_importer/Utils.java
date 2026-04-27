package cz.trinera.anakon.data_importer;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.RestClient;
import org.slf4j.Logger;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class Utils {

    public static ElasticsearchClient createElasticClient(Properties props, ObjectMapper mapper) {
        String serverUrl = props.getProperty("es.url");
        String user = props.getProperty("es.username");
        String password = props.getProperty("es.password");

        BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        boolean hasCredentials = user != null && !user.isEmpty();

        if (hasCredentials) {
            credentialsProvider.setCredentials(
                    AuthScope.ANY,
                    new UsernamePasswordCredentials(user, password)
            );
        }

        RestClient restClient = RestClient.builder(HttpHost.create(serverUrl))
                .setHttpClientConfigCallback(httpClientBuilder ->
                        httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider)
                ).build();

        ElasticsearchTransport transport = new RestClientTransport(restClient, new JacksonJsonpMapper(mapper));

        return new ElasticsearchClient(transport);
    }

    public static void stopElasticsearchClient(ElasticsearchClient esClient) {
        try {
            esClient._transport().close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static Properties loadProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream input = Utils.class.getClassLoader().getResourceAsStream("config.properties")) {
            props.load(input);
        }
        return props;
    }

    public static Properties loadProperties(Path file) throws IOException {
        Properties props = new Properties();
        try (InputStream input = Files.newInputStream(file,  StandardOpenOption.READ)) {
            props.load(input);
        }
        return props;
    }

    public static boolean isXmlFile(Path path) throws IOException {
        String mime = Files.probeContentType(path);
        if ("application/xml".equals(mime) || "text/xml".equals(mime))
            return true;

        return path.getFileName().endsWith(".xml");
    }

    public static String extractRecordId(MarcRecord record) {
        List<MarcField> idFields = record.getFields("001");
        return idFields.isEmpty()
                ? String.valueOf(record.hashCode())
                : idFields.getLast().getValue();
    }

    public static String makeId(String library, String base, String externalId) {
        return library + ":" + base + ":" + externalId;
    }

    public static String toHumanReadable(Duration duration) {
        List<String> parts = new ArrayList<>();
        if (duration.toHoursPart() > 0)   parts.add(duration.toHoursPart() + "h");
        if (duration.toMinutesPart() > 0) parts.add(duration.toMinutesPart() + "m");
        if (duration.toSecondsPart() > 0) parts.add(duration.toSecondsPart() + "s");
        if (duration.toMillisPart() > 0)  parts.add(duration.toMillisPart() + "ms");
        return parts.isEmpty() ? "0ms" : String.join(" ", parts);
    }

    public static class SyncCounter {
        public final AtomicLong totalItems = new AtomicLong();
        public final AtomicLong totalCreated = new AtomicLong();
        public final AtomicLong totalUpdated = new AtomicLong();
        public final AtomicLong totalDeleted = new AtomicLong();

        public void add(long items, long created, long updated, long deleted) {
            this.totalItems.addAndGet(items);
            this.totalCreated.addAndGet(created);
            this.totalUpdated.addAndGet(updated);
            this.totalDeleted.addAndGet(deleted);
        }

        public void logFinalSummary(Logger log) {
            log.info("Elasticsearch sync complete for {} total items. Created: {}, Updated: {}, Deleted: {}",
                    totalItems.get(), totalCreated.get(), totalUpdated.get(), totalDeleted.get());
        }

        public void printFinalSummary() {
            System.out.printf("Elasticsearch sync complete for %s total items. Created: %s, Updated: %s, Deleted: %s%n",
                    totalItems.get(), totalCreated.get(), totalUpdated.get(), totalDeleted.get());
        }
    }

    public static class HashUtils {
        // 1. Configure Jackson to sort keys alphabetically
        private static final ObjectMapper MAPPER = new ObjectMapper()
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

        public static String computeDataHash(Map<String, ?> fields) {
            try {
                Map<String, Object> toHash = new TreeMap<>(fields); // TreeMap also sorts keys
                toHash.remove("_import_timestamp");
                toHash.remove("_import_source");
                toHash.remove("errors");

                byte[] jsonBytes = MAPPER.writeValueAsBytes(toHash);

                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hashBytes = digest.digest(jsonBytes);

                return HexFormat.of().formatHex(hashBytes);
            } catch (Exception e) {
                throw new RuntimeException("Failed to compute hash", e);
            }
        }
    }

}
