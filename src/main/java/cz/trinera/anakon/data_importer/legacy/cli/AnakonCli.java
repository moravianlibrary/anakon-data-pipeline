package cz.trinera.anakon.data_importer.legacy.cli;

import cz.trinera.anakon.data_importer.legacy.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ExitCode;

import java.time.Duration;
import java.util.Map;

import static picocli.CommandLine.Model.UsageMessageSpec.SECTION_KEY_COMMAND_LIST;

@Command(name = "anakon-data-importer",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "Tool for managing, splitting, and indexing Marc21 files.",
        subcommands = {
                SplitCommand.class,
                IndexCommand.class,
                DownloadCommand.class,
        })
public class AnakonCli implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    public static void main(String[] args) {
        System.setProperty("slf4j.internal.verbosity", "WARN");
        Logger log = LoggerFactory.getLogger(AnakonCli.class);

        long startTime = System.nanoTime();

        CommandLine cmd = new CommandLine(new AnakonCli());
        cmd.getHelpSectionMap().put(SECTION_KEY_COMMAND_LIST, AnakonCli::buildCommandTree);

        int exitCode;
        try {
            exitCode = cmd.execute(args);
        } catch (Exception ex) {
            log.error("Failed running command {}", args, ex);
            System.err.println("Anakon cli exit: " + ex);
            exitCode = ExitCode.USAGE;
        }

        System.out.printf("Execution took %s\n", Utils.toHumanReadable(Duration.ofNanos(System.nanoTime() - startTime)));
        System.exit(exitCode);
    }

    private static String buildCommandTree(CommandLine.Help help) {
        StringBuilder sb = new StringBuilder();

        for (Map.Entry<String, CommandLine> entry : help.commandSpec().subcommands().entrySet()) {
            String cmdName = entry.getKey();
            String cmdDesc = entry.getValue().getCommandSpec().usageMessage().description()[0];

            sb.append(String.format("  %-10s %s\n", cmdName, cmdDesc));

            Map<String, CommandLine> subSubCmds = entry.getValue().getSubcommands();
            for (Map.Entry<String, CommandLine> subEntry : subSubCmds.entrySet()) {
                String subName = subEntry.getKey();
                String subDesc = subEntry.getValue().getCommandSpec().usageMessage().description()[0];

                sb.append(String.format("    %-8s %s\n", subName, subDesc));
            }
        }
        return sb.toString();
    }
}
