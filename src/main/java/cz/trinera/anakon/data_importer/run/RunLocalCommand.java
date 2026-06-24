package cz.trinera.anakon.data_importer.run;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;

@Slf4j
@Command(name = "local",
        description = "Run a pipeline of commands from a local file.",
        mixinStandardHelpOptions = true)
public class RunLocalCommand implements Callable<Integer> {

    @ParentCommand
    public RunCommand parent;

    @Override
    public Integer call() throws Exception {
        Path splitPath = parent.outputPath.resolve("split/" + parent.base);
        Path processedPath = parent.outputPath.resolve("processed/" + parent.base);

        parent.runInDirectory(parent.pathToFile.getParent(), splitPath, processedPath);

        return ExitCode.OK;
    }
}
