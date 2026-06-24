package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.download.Downloader;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpacker;
import cz.trinera.anakon.data_importer.download.archive.ArchiveUnpackers;
import cz.trinera.anakon.data_importer.index.Indexer;
import cz.trinera.anakon.data_importer.process.Processor;
import cz.trinera.anakon.data_importer.split.Splitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "remote",
        description = "Run a pipeline of commands from a remote server.",
        mixinStandardHelpOptions = true,
        subcommands = {
                RunRemoteAlephCommand.class,
        })
public class RunRemoteCommand implements Callable<Integer> {

    @ParentCommand
    public RunCommand parent;

    @Option(names = {"-u", "--url"}, required = true, description = "Url to download", scope = ScopeType.INHERIT)
    public URI url;

    @Inject
    private Downloader downloader;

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
        Path downloadDirectory = parent.outputPath.resolve("download", parent.base);
        Path unpackDirectory = parent.outputPath.resolve("download", parent.base);
        Path splitPath = parent.outputPath.resolve("split/" + parent.base);
        Path processedPath = parent.outputPath.resolve("processed/" + parent.base);
        cleanDirectoriesBeforeRun(downloadDirectory, unpackDirectory, splitPath, processedPath);

        Path downloadedFile = downloader.downloadFile(url, downloadDirectory);

        ArchiveUnpacker unpacker = unpackers.resolveUnpacker(downloadedFile);
        unpacker.unpack(downloadedFile, unpackDirectory);

        parent.runInDirectory(unpackDirectory, splitPath, processedPath);

        return ExitCode.OK;
    }

    private static void cleanDirectoriesBeforeRun(Path downloadDirectory, Path unpackDirectory, Path splitPath, Path processedPath) throws IOException {
        FileUtils.deleteDirectory(downloadDirectory.toFile());
        FileUtils.deleteDirectory(unpackDirectory.toFile());
        FileUtils.deleteDirectory(splitPath.toFile());
        FileUtils.deleteDirectory(processedPath.toFile());
    }
}
