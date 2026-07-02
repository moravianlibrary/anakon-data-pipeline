package cz.trinera.anakon.data_importer.split;

import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine.ExitCode;

import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.Command;
import static picocli.CommandLine.Option;

@Slf4j
@Command(name = "split",
        description = "Split an M21 file (XML or binary) into smaller chunks.",
        mixinStandardHelpOptions = true)
public class SplitCommand implements Callable<Integer> {

    @Option(names = {"-i", "--input"}, required = true, description = "Path to input file/dir")
    private Path inputPath;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @Option(names = {"-r", "--records"}, required = true, description = "Records per file")
    private int recordsPerFile;

    @Inject
    Splitter splitter;

    @Override
    public Integer call() throws Exception {
        log.info("Splitting {} into smaller chunks...", inputPath);

        splitter.splitFile(inputPath, outputPath, recordsPerFile);

        return ExitCode.OK;
    }

}
