package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.time.FlexibleDateConverter;
import cz.trinera.anakon.data_importer.download.aleph.AlephDownloader;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.Processor;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "aleph",
        description = "Run a pipeline of commands from Aleph server.",
        mixinStandardHelpOptions = true)
public class RunRemoteAlephCommand implements Callable<Integer> {

    @ParentCommand
    public RunRemoteCommand parent;

    @Option(names = {"-s", "--set"}, required = true, description = "Aleph set")
    public String setId;

    @Option(names = {"-d", "--date", "--from"},
            description = "Export date. Can be 'today', 'yesterday', 'N' (days ago), or 'yyyy-MM-dd'",
            converter = FlexibleDateConverter.class)
    LocalDate fromDate = LocalDate.now();

    @Inject
    private AlephDownloader alephDownloader;

    @Inject
    private ArchiveUnpackers unpackers;

    @Inject
    private Splitter splitter;

    @Inject
    private Processor processor;

    @Inject
    private Indexer indexer;

    @Override
    public Integer call() throws Exception {
        RunCommand rootParent = parent.parent;

        Path downloadDirectory = rootParent.outputPath.resolve("download", rootParent.base);
        Path splitDirectory = rootParent.outputPath.resolve("split", rootParent.base);
        Path processedPath = rootParent.outputPath.resolve("processed/" + rootParent.base);
        cleanDirectoriesBeforeRun(downloadDirectory, splitDirectory, processedPath);

        List<Path> paths = alephDownloader.downloadFromDate(parent.url, setId, fromDate.atStartOfDay(), downloadDirectory);

        for (Path path : paths) {
            splitter.splitFile(path, splitDirectory, 5000);
        }

        ProcessContext context = new ProcessContext(
                rootParent.library,
                rootParent.base,
                splitDirectory,
                processedPath,
                rootParent.additionalControlFields
        );

        processor.processDirectory(downloadDirectory, context);

        indexer.indexDirectory(processedPath, rootParent.config);

        return ExitCode.OK;
    }

    private static void cleanDirectoriesBeforeRun(Path downloadDirectory, Path splitDirectory, Path processedPath) throws IOException {
        FileUtils.deleteDirectory(downloadDirectory.toFile());
        FileUtils.deleteDirectory(splitDirectory.toFile());
        FileUtils.deleteDirectory(processedPath.toFile());
    }

}
