package cz.trinera.anakon.data_importer.common;

import static picocli.CommandLine.Option;

public class DryRunMixin {

    @Option(names = {"-d", "--dry-run"},
            description = "Simulate the operation without actually making changes.")
    public boolean isDryRun;

}
