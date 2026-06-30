package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.file.FileUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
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
        cleanDirectoriesBeforeRun(splitPath, processedPath);

        parent.runInDirectory(parent.pathToFile.getParent(), splitPath, processedPath);
        cleanDirectoriesAfterRun(splitPath, processedPath);

        return ExitCode.OK;
    }

    private static void cleanDirectoriesAfterRun(Path splitPath, Path processedPath) throws IOException {
        FileUtils.deleteIfEmpty(splitPath);
        FileUtils.deleteIfEmpty(processedPath);
    }

    private static void cleanDirectoriesBeforeRun(Path splitPath, Path processedPath) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(splitPath);
        FileUtils.deleteDirectory(processedPath);
    }
}
