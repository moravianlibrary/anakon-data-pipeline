package cz.trinera.anakon.data_importer.delete;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import cz.trinera.anakon.data_importer.common.elastic.ElasticClientFactory;
import cz.trinera.anakon.data_importer.index.elastic.ElasticChangesCounter;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

import static cz.trinera.anakon.data_importer.index.elastic.ElasticChangesCounter.ElasticDiff;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Deleter {

    private final IdLinesReader linesReader;
    private final ElasticClientFactory esClientFactory;
    private final ElasticChangesCounter changesCounter;

    public ElasticDiff deleteDirectory(Path inputDirectory, Properties config) throws IOException {
        if (inputDirectory.toFile().isFile()) {
            throw new IllegalArgumentException("Input must be a directory");
        }

        File[] files = Objects.requireNonNull(inputDirectory.toFile().listFiles((_, _) -> true));
        Arrays.sort(files, Comparator.comparingInt(f -> Integer.parseInt(f.getName().replaceAll("[^0-9]", ""))));

        ElasticDiff totalDiff = ElasticDiff.empty();
        for (File file : files) {
            ElasticDiff changes = deleteFile(file.toPath(), config);
            totalDiff = totalDiff.merge(changes);
        }
        return totalDiff;
    }

    public ElasticDiff deleteFile(Path inputFile, Properties config) throws IOException {
        log.debug("Indexing file {}.", inputFile);

        if (inputFile.toFile().isDirectory()) {
            throw new IllegalArgumentException("Input must be a file");
        }

        List<String> lines = linesReader.readFile(inputFile);

        return batchDelete(config, lines);
    }

    private ElasticDiff batchDelete(Properties config, List<String> lines) throws IOException {
        String batchSizeProp = config.getProperty("es.batchSize");
        int batchSize = (batchSizeProp != null) ? Integer.parseInt(batchSizeProp) : 1000;

        ElasticsearchClient esClient = esClientFactory.createClient(config);
        String indexName = config.getProperty("es.index");

        ElasticDiff totalDiff = ElasticDiff.empty();
        for (int i = 0; i < lines.size(); i += batchSize) {
            int end = Math.min(lines.size(), i + batchSize);

            List<String> batch = lines.subList(i, end);

            BulkRequest bulkRequest = buildRequest(indexName, batch);

            BulkResponse response = esClient.bulk(bulkRequest);
            ElasticDiff changes = changesCounter.calculateChange(response.items());
            log.debug("{} changes detected.", changes);

            totalDiff = totalDiff.merge(changes);
        }
        return totalDiff;
    }

    public BulkRequest buildRequest(String index, List<String> lines) {
        BulkRequest.Builder request = new BulkRequest.Builder();
        for (String id : lines) {
            request.operations(op -> op
                    .delete(idx -> idx
                            .index(index)
                            .id(id)
                    )
            );
        }

        return request.build();
    }

}
