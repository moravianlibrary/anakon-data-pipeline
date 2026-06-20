package cz.trinera.anakon.data_importer.legacy.cli;

import cz.trinera.anakon.data_importer.legacy.cli.index.IndexAlephCommand;
import cz.trinera.anakon.data_importer.legacy.cli.index.IndexDeleteCommand;
import cz.trinera.anakon.data_importer.legacy.cli.index.IndexLocalCommand;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;

@Slf4j
@Command(name = "index",
        description = "Index records into ElasticSearch",
        subcommands = {
                IndexAlephCommand.class,
                IndexLocalCommand.class,
                IndexDeleteCommand.class
        })
public class IndexCommand implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    public static class SharedOptions {

        @Option(names = {"--dry-run"}, description = "Dry run (simulate without indexing)")
        public boolean dryRun;

        @Option(names = {"-c", "--config"}, required = true, description = "Config properties file")
        public Path configFile;

        public String libraryId;

        public String baseId;

        @Option(names = {"-l", "--library"}, required = true, description = "Library ID")
        public void setLibraryId(String libraryId) {
            this.libraryId = libraryId;
            MDC.put("library", libraryId);
        }

        @Option(names = {"-b", "--base"}, required = true, description = "Base ID")
        public void setBaseId(String baseId) {
            this.baseId = baseId;
            MDC.put("base", baseId);
        }


    }
}
