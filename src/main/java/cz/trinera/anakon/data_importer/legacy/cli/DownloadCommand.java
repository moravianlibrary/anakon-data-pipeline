package cz.trinera.anakon.data_importer.legacy.cli;

import cz.trinera.anakon.data_importer.legacy.cli.download.DownloadAlephCommand;
import cz.trinera.anakon.data_importer.legacy.cli.download.DownloadMzkCommand;
import lombok.extern.slf4j.Slf4j;

import static picocli.CommandLine.Command;
import static picocli.CommandLine.usage;

@Slf4j
@Command(name = "download",
        description = "Download a M21 change files from remote server.",
        subcommands = {
                DownloadAlephCommand.class,
                DownloadMzkCommand.class
        })
public class DownloadCommand implements Runnable {

    @Override
    public void run() {
        usage(this, System.out);
    }

}
