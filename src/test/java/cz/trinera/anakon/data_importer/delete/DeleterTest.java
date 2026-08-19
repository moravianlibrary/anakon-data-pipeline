package cz.trinera.anakon.data_importer.delete;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.index.ElasticsearchAdminClient;
import cz.trinera.anakon.data_importer.index.IndexBulkRequestBuilder;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.index.JsonLinesReader;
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
class DeleterTest {

    @Container
    static ElasticsearchContainer elastic = new ElasticsearchContainer(
            "docker.elastic.co/elasticsearch/elasticsearch:8.12.2")
            .withEnv("xpack.security.enabled", "false");

    static Properties config;
    static Indexer indexer;
    static Deleter deleter;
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
        deleter = new Deleter(new IdLinesReader());
    }

    @AfterAll
    static void teardown() throws IOException {
        adminClient.close();
    }

    @Test
    void deleteFile_givenPlainRecordIds_deletesMatchingDocuments() throws IOException {
        index("mzk", "MZK01", "000000148");
        Path deleteFile = writeDeleteFile("deleted-plain.sys", "000000148");

        ElasticDiff result = deleter.deleteFile(deleteFile, "mzk", "MZK01", config);

        assertThat(result.deleted()).isEqualTo(1);
        assertThat(result.failed()).isZero();
    }

    @Test
    void deleteFile_givenAnotherBase_leavesDocumentUntouched() throws IOException {
        index("mzk", "MZK01", "000000153");
        Path deleteFile = writeDeleteFile("deleted-other-base.sys", "000000153");

        ElasticDiff result = deleter.deleteFile(deleteFile, "mzk", "MZK03", config);

        assertThat(result.deleted()).isZero();
        assertThat(result.failed()).isZero();
        assertThat(adminClient.getDocumentSource("anakon_test", "mzk:MZK01:000000153")).isNotNull();
    }

    @Test
    void deleteDirectory_deletesIdsFromEveryFile() throws IOException {
        index("mzk", "MZK01", "000000200");
        index("mzk", "MZK01", "000000201");

        Path deleteDir = Files.createDirectory(tempDir.resolve("deletes"));
        Files.writeString(deleteDir.resolve("1.sys"), "000000200\n");
        Files.writeString(deleteDir.resolve("2.sys"), "000000201\n");

        ElasticDiff result = deleter.deleteDirectory(deleteDir, "mzk", "MZK01", config);

        assertThat(result.deleted()).isEqualTo(2);
        assertThat(result.failed()).isZero();
    }

    private void index(String library, String base, String recordId) throws IOException {
        String document = """
                {"id":"%s:%s:%s","leader":"00000cz  a2200000n  4500","library":"%s","base":"%s",\
                "_import_source":"test.m21","_import_timestamp":"2026-01-01T00:00",\
                "_data_hash":"hash_%s","cf_001":"%s"}
                """.formatted(library, base, recordId, library, base, recordId, recordId);

        Path jsonl = tempDir.resolve(recordId + ".m21.jsonl");
        Files.writeString(jsonl, document);
        indexer.indexFile(jsonl, config);
    }

    private Path writeDeleteFile(String name, String... recordIds) throws IOException {
        Path deleteFile = tempDir.resolve(name);
        Files.writeString(deleteFile, String.join("\n", recordIds) + "\n");
        return deleteFile;
    }
}
