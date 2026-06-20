package cz.trinera.anakon.data_importer.legacy.cli.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.legacy.cli.IndexCommand;
import cz.trinera.anakon.data_importer.legacy.marc.indexer.MarcRecordIndexer;
import cz.trinera.anakon.data_importer.legacy.marc.indexer.MarcIndexer;
import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticIndexer;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Callable;

import static picocli.CommandLine.ExitCode;

@Slf4j
@Command(name = "local",
        description = "Index M21 files or directories (XML or binary).",
        mixinStandardHelpOptions = true)
public class IndexLocalCommand implements Callable<Integer> {

    @Mixin
    private IndexCommand.SharedOptions parent;

    @Option(names = {"-i", "--input"}, required = true, description = "Input file or directory")
    public Path inputPath;

    @Option(names = {"-cf", "--control-fields"}, split = ",", description = "Additional control fields")
    public Set<String> additionalControlFields = Set.of();

    @Override
    public Integer call() throws Exception {
        log.info("Indexing {} for library {} and base {}", inputPath, parent.libraryId, parent.baseId);

        Properties properties = Utils.loadProperties(parent.configFile);
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());
        Utils.SyncCounter syncCounter = new Utils.SyncCounter();

        try (ElasticIndexer elasticIndexer = new ElasticIndexer(elasticClient, properties.getProperty("es.index"), syncCounter)) {
            MarcRecordIndexer recordIndexer = new MarcRecordIndexer(parent.libraryId, parent.baseId, additionalControlFields, elasticIndexer);
            MarcIndexer marcIndexer = new MarcIndexer(recordIndexer);

            if (Files.isDirectory(inputPath)) {
                marcIndexer.processDir(inputPath);
            } else {
                marcIndexer.processFile(inputPath);
            }
        } finally {
            syncCounter.logFinalSummary(log);
            syncCounter.printFinalSummary();
            Utils.stopElasticsearchClient(elasticClient);
        }

        return ExitCode.OK;
    }
}
