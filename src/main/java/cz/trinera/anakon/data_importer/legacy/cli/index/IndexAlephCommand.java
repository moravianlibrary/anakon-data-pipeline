package cz.trinera.anakon.data_importer.legacy.cli.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.cli.IndexCommand;
import cz.trinera.anakon.data_importer.legacy.infra.aleph.AlephHttpClient;
import cz.trinera.anakon.data_importer.legacy.infra.aleph.AlephIndexer;
import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticIndexer;
import cz.trinera.anakon.data_importer.legacy.marc.indexer.MarcRecordIndexer;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Callable;

import static picocli.CommandLine.ExitCode;
import static picocli.CommandLine.Mixin;

@Slf4j
@Command(name = "aleph",
        description = "Index Marc21 from Aleph database.",
        mixinStandardHelpOptions = true)
public class IndexAlephCommand implements Callable<Integer> {

    @Mixin
    private IndexCommand.SharedOptions parent;

    @Option(names = {"-s", "--set"}, required = true, description = "Aleph set")
    public String setId;

    @Option(names = {"-f", "--from"}, converter = LocalDateConverter.class, description = "Index from date (format: dd-MM-yyyy)")
    public LocalDate fromDate;

    @Option(names = {"-cf", "--control-fields"}, split = ",", description = "Additional control fields")
    public Set<String> additionalControlFields = Set.of();

    @Override
    public Integer call() throws Exception {
        log.info("Indexing Aleph {} from {} for library {} and base {}", setId, fromDate, parent.libraryId, parent.baseId);

        Properties properties = Utils.loadProperties(parent.configFile);
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());
        Utils.SyncCounter syncCounter = new Utils.SyncCounter();

        try (ElasticIndexer indexer = new ElasticIndexer(elasticClient, properties.getProperty("es.index"), syncCounter)) {
            MarcRecordIndexer recordIndexer = new MarcRecordIndexer(parent.libraryId, parent.baseId, additionalControlFields, indexer);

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

    static class LocalDateConverter implements CommandLine.ITypeConverter<LocalDate> {
        @Override
        public LocalDate convert(String value) throws Exception {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        }
    }
}
