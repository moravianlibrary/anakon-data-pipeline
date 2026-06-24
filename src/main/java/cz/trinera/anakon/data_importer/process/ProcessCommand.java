package cz.trinera.anakon.data_importer.process;

import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "process",
        description = "Process a M21 file (XML or binary) into elastic data.",
        mixinStandardHelpOptions = true)
public class ProcessCommand implements Callable<Integer> {

    @Option(names = {"-l", "--library"}, required = true, description = "Library the file belongs to")
    private String library;

    @Option(names = {"-b", "--base"}, required = true, description = "Library base the file belongs to")
    private String base;

    @Option(names = {"-i", "--input"}, required = true, description = "Path to input file/dir")
    private Path inputPath;

    @Option(names = {"-o", "--output"}, required = true, description = "Directory for output")
    private Path outputPath;

    @Option(names = {"-cf", "--control-fields"}, split = ",", description = "Additional control fields")
    public Set<String> additionalControlFields = Set.of();

    @Inject
    ProcessContext context;

    @Inject
    Processor processor;

    @Override
    public Integer call() throws IOException {

        context.initialize(library, base, inputPath, outputPath, additionalControlFields);
        context.setLibrary(library);

        if (Files.isDirectory(inputPath)) {
            processor.processDirectory(inputPath);
        } else {
            processor.processFile(inputPath);
        }

        return ExitCode.OK;
    }
}
