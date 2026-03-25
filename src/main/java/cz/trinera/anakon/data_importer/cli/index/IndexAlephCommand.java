package cz.trinera.anakon.data_importer.cli.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.cli.IndexCommand;
import cz.trinera.anakon.data_importer.marc.indexer.MarcRecordIndexer;
import cz.trinera.anakon.data_importer.marc.mapper.MarcElasticAutoFixer;
import cz.trinera.anakon.data_importer.marc.indexer.MarcValidator;
import cz.trinera.anakon.data_importer.Utils;
import cz.trinera.anakon.data_importer.infra.aleph.AlephHttpClient;
import cz.trinera.anakon.data_importer.infra.aleph.AlephIndexer;
import cz.trinera.anakon.data_importer.infra.elastic.ElasticIndexer;
import cz.trinera.anakon.data_importer.marc.mapper.MarcElasticMapper;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.LocalDate;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "aleph",
        description = "Index Marc21 from Aleph database.",
        mixinStandardHelpOptions = true)
public class IndexAlephCommand implements Callable<Integer> {

    @Mixin
    private IndexCommand.SharedOptions parent;

    @Option(names = {"-s", "--set"}, required = true, description = "Aleph set")
    public String setId;

    @Option(names = {"-f", "--from"}, description = "Index from date (format: yyyy-MM-dd)")
    public LocalDate fromDate;

    @Option(names = {"-cf", "--control-fields"}, description = "Additional control fields")
    public Set<String> additionalControlFields = Set.of();

    @Override
    public Integer call() throws Exception {
        log.info("Indexing Aleph {} from {} for library {} and base {}", setId, fromDate, parent.libraryId, parent.baseId);

        Properties properties = Utils.loadProperties(parent.configFile);
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());
        Utils.SyncCounter syncCounter = new Utils.SyncCounter();

        try (ElasticIndexer indexer = new ElasticIndexer(elasticClient, properties.getProperty("es.index"), syncCounter)) {
            MarcValidator validator = new MarcValidator();
            MarcElasticAutoFixer autoFixer = new MarcElasticAutoFixer(parent.libraryId, parent.baseId);
            MarcElasticMapper mapper = new MarcElasticMapper(parent.libraryId, parent.baseId, additionalControlFields, autoFixer);
            MarcRecordIndexer recordIndexer = new MarcRecordIndexer(validator, mapper, indexer);

            AlephHttpClient alephHttpClient = new AlephHttpClient();
            AlephIndexer alephIndexer = new AlephIndexer(alephHttpClient, recordIndexer);

            if (fromDate == null) {
                alephIndexer.processSet(setId);
            } else {
                alephIndexer.processSet(setId, fromDate.atStartOfDay());
            }
        } finally {
            syncCounter.logFinalSummary(log);
            syncCounter.printFinalSummary();
            Utils.stopElasticsearchClient(elasticClient);
        }

        return ExitCode.OK;
    }
}
