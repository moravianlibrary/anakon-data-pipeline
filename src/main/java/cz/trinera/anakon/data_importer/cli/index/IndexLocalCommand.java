package cz.trinera.anakon.data_importer.cli.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.cli.IndexCommand;
import cz.trinera.anakon.data_importer.marc.indexer.MarcRecordIndexer;
import cz.trinera.anakon.data_importer.marc.mapper.MarcElasticAutoFixer;
import cz.trinera.anakon.data_importer.marc.indexer.MarcIndexer;
import cz.trinera.anakon.data_importer.marc.indexer.MarcValidator;
import cz.trinera.anakon.data_importer.Utils;
import cz.trinera.anakon.data_importer.infra.elastic.ElasticIndexer;
import cz.trinera.anakon.data_importer.marc.mapper.MarcElasticMapper;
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

    @Option(names = {"-cf", "--control-fields"}, description = "Additional control fields")
    public Set<String> additionalControlFields = Set.of();

    @Override
    public Integer call() throws Exception {
        log.info("Indexing {} for library {} and base {}", inputPath, parent.libraryId, parent.baseId);

        Properties properties = Utils.loadProperties(parent.configFile);
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());
        Utils.SyncCounter syncCounter = new Utils.SyncCounter();

        try (ElasticIndexer elasticIndexer = new ElasticIndexer(elasticClient, properties.getProperty("es.index"), syncCounter)) {
            MarcValidator validator = new MarcValidator();
            MarcElasticAutoFixer autoFixer = new MarcElasticAutoFixer(parent.libraryId, parent.baseId);
            MarcElasticMapper mapper = new MarcElasticMapper(parent.libraryId, parent.baseId, additionalControlFields, autoFixer);
            MarcRecordIndexer recordIndexer = new MarcRecordIndexer(validator, mapper, elasticIndexer);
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
