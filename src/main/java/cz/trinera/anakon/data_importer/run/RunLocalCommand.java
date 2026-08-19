package cz.trinera.anakon.data_importer.run;

import cz.trinera.anakon.data_importer.common.file.FileUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Callable;

import static picocli.CommandLine.*;
import static picocli.CommandLine.Model.CommandSpec;

@Slf4j
@Command(name = "local",
        description = "Run a pipeline of commands from a local file.",
        mixinStandardHelpOptions = true)
public class RunLocalCommand implements Callable<Integer> {

    @ParentCommand
    public RunCommand parent;

    @Spec
    CommandSpec spec;

    @Override
    public Integer call() throws Exception {
        parent.requireFile(spec);

        try (AutoCloseable ignored = parent.mdcContext()) {
            log.info("[*] Starting local run for {}/{} (runId={})", parent.library, parent.base, parent.runId);

            Path splitPath = parent.scopedPath("split");
            Path processedPath = parent.scopedPath("processed");
            cleanDirectoriesBeforeRun(splitPath, processedPath);

            Path inputFile = parent.pathToFile.toAbsolutePath().normalize();

            try {
                parent.runInDirectory(inputFile.getParent(), inputFile, splitPath, processedPath);
            } finally {
                cleanDirectoriesAfterRun(splitPath, processedPath);
            }

            log.info("[+] Finished local run for {}/{} (runId={})", parent.library, parent.base, parent.runId);
            return ExitCode.OK;
        }
    }

    private static void cleanDirectoriesAfterRun(Path splitPath, Path processedPath) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(splitPath);
        FileUtils.deleteDirectory(processedPath);
    }

    private static void cleanDirectoriesBeforeRun(Path splitPath, Path processedPath) throws IOException, InterruptedException {
        FileUtils.deleteDirectory(splitPath);
        FileUtils.deleteDirectory(processedPath);
    }
}
