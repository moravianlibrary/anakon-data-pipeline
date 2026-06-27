package cz.trinera.anakon.data_importer.index;

import cz.trinera.anakon.data_importer.common.elastic.ElasticsearchService;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

import static cz.trinera.anakon.data_importer.common.elastic.ElasticChangesCounter.ElasticDiff;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Indexer {

    private final JsonLinesReader linesReader;
    private final IndexBulkRequestBuilder bulkRequestBuilder;

    public ElasticDiff indexDirectory(Path inputDirectory, Properties config) throws IOException {
        if (inputDirectory.toFile().isFile()) {
            throw new IllegalArgumentException("Input must be a directory");
        }

        File[] files = Objects.requireNonNull(inputDirectory.toFile().listFiles((_, _) -> true));
        Arrays.sort(files, Comparator.comparingInt(f -> Integer.parseInt(f.getName().replaceAll("[^0-9]", ""))));

        ElasticDiff totalDiff = ElasticDiff.empty();
        for (File file : files) {
            ElasticDiff changes = indexFile(file.toPath(), config);
            totalDiff = totalDiff.merge(changes);
        }
        return totalDiff;
    }

    public ElasticDiff indexFile(Path inputFile, Properties config) throws IOException {
        log.debug("Indexing file {}.", inputFile);

        if (inputFile.toFile().isDirectory()) {
            throw new IllegalArgumentException("Input must be a file");
        }

        List<Map<String, Object>> lines = linesReader.readFile(inputFile);

        try (ElasticsearchService esService = new ElasticsearchService(config)) {
            return esService.batch(lines, bulkRequestBuilder);
        }
    }

}
