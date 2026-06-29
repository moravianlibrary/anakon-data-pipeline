package cz.trinera.anakon.data_importer.index;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;
import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class IndexerTest {

    @Container
    static ElasticsearchContainer elastic = new ElasticsearchContainer(
            "docker.elastic.co/elasticsearch/elasticsearch:8.12.2")
            .withEnv("xpack.security.enabled", "false");

    static Properties config;
    static Indexer indexer;
    static ElasticsearchAdminClient adminClient;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void setup() throws IOException {
        config = new Properties();
        config.setProperty("es.host", elastic.getHost());
        config.setProperty("es.port", String.valueOf(elastic.getMappedPort(9200)));
        config.setProperty("es.scheme", "http");
        config.setProperty("es.username", "elastic");
        config.setProperty("es.password", "test");
        config.setProperty("es.index", "anakon_test");
        config.setProperty("es.batchSize", "1000");

        adminClient = new ElasticsearchAdminClient(elastic.getHost(), elastic.getMappedPort(9200));
        adminClient.createIndex("anakon_test", Files.readString(Path.of("index-settings.json")));

        indexer = new Indexer(new JsonLinesReader(new ObjectMapper()), new IndexBulkRequestBuilder());
    }

    @AfterAll
    static void teardown() throws IOException {
        adminClient.close();
    }

    @Test
    void indexFile_newDocument_returnsCreated() throws IOException {
        Path jsonl = writeJsonl(tempDir.resolve("new.m21.jsonl"),
                doc("tc-new-001", "hash_v1"));

        ElasticDiff result = indexer.indexFile(jsonl, config);

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.failed()).isZero();
    }

    @Test
    void indexFile_sameDocumentSameHash_returnsNoop() throws IOException {
        String content = doc("tc-noop-001", "hash_v1");
        indexer.indexFile(writeJsonl(tempDir.resolve("noop_a.m21.jsonl"), content), config);

        ElasticDiff result = indexer.indexFile(writeJsonl(tempDir.resolve("noop_b.m21.jsonl"), content), config);

        assertThat(result.created()).isZero();
        assertThat(result.updated()).isZero();
        assertThat(result.failed()).isZero();
    }

    @Test
    void indexFile_sameDocumentChangedHash_returnsUpdated() throws IOException {
        indexer.indexFile(writeJsonl(tempDir.resolve("upd_a.m21.jsonl"), doc("tc-upd-001", "hash_v1")), config);

        ElasticDiff result = indexer.indexFile(writeJsonl(tempDir.resolve("upd_b.m21.jsonl"), doc("tc-upd-001", "hash_v2")), config);

        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.failed()).isZero();
    }

    private static Path writeJsonl(Path path, String content) throws IOException {
        Files.writeString(path, content);
        return path;
    }

    private static String doc(String id, String dataHash) {
        return """
                {"id":"LIB:BASE:%s","leader":"00000cz  a2200000n  4500","library":"LIB","base":"BASE",\
                "_import_source":"test.m21","_import_timestamp":"2026-01-01T00:00",\
                "_data_hash":"%s","cf_001":["%s"]}
                """.formatted(id, dataHash, id);
    }
}
