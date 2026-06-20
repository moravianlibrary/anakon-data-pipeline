package cz.trinera.anakon.data_importer.legacy.cli.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.legacy.cli.IndexCommand;
import cz.trinera.anakon.data_importer.legacy.marc.MarcDeleter;
import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticDeleter;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.Command;
import picocli.CommandLine.ExitCode;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.Callable;

@Slf4j
@Command(name = "delete",
        description = "Delete M21 records from Elastic using file or directories.",
        mixinStandardHelpOptions = true)
public class IndexDeleteCommand implements Callable<Integer> {

    @Mixin
    private IndexCommand.SharedOptions parent;

    @Option(names = {"-i", "--input"}, required = true, description = "Input file or directory")
    public Path inputPath;

    @Override
    public Integer call() throws Exception {
        log.info("Deleting {} for library {} and base {}", inputPath, parent.libraryId, parent.baseId);

        Properties properties = Utils.loadProperties(parent.configFile);
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());
        Utils.SyncCounter syncCounter = new Utils.SyncCounter();

        try (ElasticDeleter elasticDeleter = new ElasticDeleter(elasticClient, properties.getProperty("es.index"), syncCounter)) {
            MarcDeleter marcDeleter = new MarcDeleter(elasticDeleter, parent.libraryId, parent.baseId);

            if (Files.isDirectory(inputPath)) {
                marcDeleter.processDir(inputPath);
            } else {
                marcDeleter.processFile(inputPath);
            }
        } finally {
            syncCounter.logFinalSummary(log);
            syncCounter.printFinalSummary();
            Utils.stopElasticsearchClient(elasticClient);
        }

        return ExitCode.OK;
    }

}
