package cz.trinera.anakon.data_importer;

import cz.trinera.anakon.data_importer.common.inject.GuiceCliFactory;
import cz.trinera.anakon.data_importer.common.inject.InjectorFactory;
import cz.trinera.anakon.data_importer.delete.DeleteCommand;
import cz.trinera.anakon.data_importer.download.DownloadCommand;
import cz.trinera.anakon.data_importer.index.IndexCommand;
import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.process.ProcessCommand;
import cz.trinera.anakon.data_importer.run.RunCommand;
import cz.trinera.anakon.data_importer.split.SplitCommand;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;
import picocli.CommandLine.Command;

import java.time.Duration;
import java.util.Map;

import static picocli.CommandLine.*;
import static picocli.CommandLine.Model.UsageMessageSpec.SECTION_KEY_COMMAND_LIST;

    @Slf4j
@Command(name = "anakon-data-importer",
        mixinStandardHelpOptions = true,
        version = "2.0",
        description = "Tool for managing, splitting, and indexing Marc21 files.",
        subcommands = {
                DownloadCommand.class,
                SplitCommand.class,
                ProcessCommand.class,
                IndexCommand.class,
                DeleteCommand.class,
                RunCommand.class,
        })
public class AnakonCli implements Runnable {

    @Override
    public void run() {
        usage(this, System.out);
    }

    public static void main(String[] args) {
        long startTime = System.nanoTime();
        int exitCode = executeCli(args);
        printExecutionTime(startTime);

        System.exit(exitCode);
    }

    private static int executeCli(String[] args) {
        GuiceCliFactory guiceFactory = new GuiceCliFactory(InjectorFactory.createInjector());
        CommandLine cmd = new CommandLine(AnakonCli.class, guiceFactory);

        cmd.setOverwrittenOptionsAllowed(true);
        cmd.getHelpSectionMap().put(SECTION_KEY_COMMAND_LIST, AnakonCli::buildCommandTree);

        cmd.setExecutionExceptionHandler((ex, commandLine, parseResult) -> {
            log.error("Failed running command {}", (Object) args, ex);
            System.err.println("Anakon cli exit: " + ex.getMessage());
            return ExitCode.USAGE;
        });

        return cmd.execute(args);
    }

    private static void printExecutionTime(long startTime) {
        Duration duration = Duration.ofNanos(System.nanoTime() - startTime);
        System.out.printf("Execution took %s%n", Utils.toHumanReadable(duration));
    }

    private static String buildCommandTree(Help help) {
        StringBuilder sb = new StringBuilder();

        for (Map.Entry<String, CommandLine> entry : help.commandSpec().subcommands().entrySet()) {
            String cmdName = entry.getKey();
            String cmdDesc = getSafeDescription(entry.getValue());
            sb.append(String.format("  %-10s %s\n", cmdName, cmdDesc));

            Map<String, CommandLine> subSubCmds = entry.getValue().getSubcommands();
            for (Map.Entry<String, CommandLine> subEntry : subSubCmds.entrySet()) {
                String subName = subEntry.getKey();
                String subDesc = getSafeDescription(subEntry.getValue());
                sb.append(String.format("    %-8s %s\n", subName, subDesc));
            }
        }
        return sb.toString();
    }

    private static String getSafeDescription(CommandLine cmd) {
        String[] descriptions = cmd.getCommandSpec().usageMessage().description();
        if (descriptions != null && descriptions.length > 0) {
            return descriptions[0];
        }
        return "No description available.";
    }
}
