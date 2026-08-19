package cz.trinera.anakon.data_importer.delete;

import co.elastic.clients.elasticsearch.core.BulkRequest;
import cz.trinera.anakon.data_importer.common.file.FileSort;
import cz.trinera.anakon.data_importer.common.elastic.DocumentId;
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
public class Deleter {

    private final IdLinesReader linesReader;

    public ElasticDiff deleteDirectory(Path inputDirectory, String library, String base, Properties config) throws IOException {
        if (inputDirectory.toFile().isFile()) {
            throw new IllegalArgumentException("Input must be a directory");
        }

        File[] files = FileSort.byNumericPrefix(inputDirectory);

        ElasticDiff totalDiff = ElasticDiff.empty();
        for (File file : files) {
            ElasticDiff changes = deleteFile(file.toPath(), library, base, config);
            totalDiff = totalDiff.merge(changes);
        }
        return totalDiff;
    }

    public ElasticDiff deleteFile(Path inputFile, String library, String base, Properties config) throws IOException {
        log.debug("Deleting ids listed in file {}.", inputFile);

        if (inputFile.toFile().isDirectory()) {
            throw new IllegalArgumentException("Input must be a file");
        }

        List<String> recordIds = linesReader.readFile(inputFile);

        try (ElasticsearchService esService = new ElasticsearchService(config)) {
            return esService.batch(recordIds, (index, batch) -> buildRequest(index, batch, library, base));
        }
    }

    public BulkRequest buildRequest(String index, List<String> recordIds, String library, String base) {
        BulkRequest.Builder request = new BulkRequest.Builder();
        for (String recordId : recordIds) {
            String id = DocumentId.of(library, base, recordId);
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
