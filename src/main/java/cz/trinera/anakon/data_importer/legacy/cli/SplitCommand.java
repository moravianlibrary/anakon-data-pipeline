package cz.trinera.anakon.data_importer.legacy.cli;

import cz.trinera.anakon.data_importer.legacy.marc.split.MarcSplitter;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "split",
        description = "Split an M21 file (XML or binary) into smaller chunks.",
        mixinStandardHelpOptions = true)
public class SplitCommand implements Callable<Integer> {

    @Option(names = {"--dry-run"}, description = "Dry run (simulate without writing files)")
    private boolean dryRun;

    @Option(names = {"-i", "--input"}, required = true, description = "Path to input file/dir")
    private Path inputPath;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @Option(names = {"-r", "--records"}, required = true, description = "Records per file")
    private int recordsPerFile;

    @Override
    public Integer call() throws Exception {
        log.debug("Splitting {} to {} with {} records per file...", inputPath, outputPath, recordsPerFile);

        new MarcSplitter(dryRun).splitFile(inputPath, outputPath, recordsPerFile);

        return ExitCode.OK;
    }
}