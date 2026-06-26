package cz.trinera.anakon.data_importer.download.aleph;

import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class AlephDownloader {

    private final AlephHttpClient alephClient;

    public List<Path> downloadFromDate(URI url, String setId, LocalDateTime from, Path downloadDirectory) throws URISyntaxException, IOException, InterruptedException {
        List<Path> paths = new ArrayList<>();

        Path currentPath = alephClient.listRecords(url, setId, from, downloadDirectory.resolve(setId + "_" + from + ".xml"));

        while (true) {
            paths.add(currentPath);

            Optional<String> resumptionToken = extractResumptionToken(currentPath);
            if (resumptionToken.isEmpty()) {
                break;
            }

            log.debug("Resuming from token: {}", resumptionToken.get());
            currentPath = alephClient.listNextRecords(url, resumptionToken.get(), downloadDirectory.resolve(setId + "_" + resumptionToken.get() + ".xml"));
        }

        return paths;
    }

    private Optional<String> extractResumptionToken(Path xmlPath) throws IOException {
        try (InputStream xml = Files.newInputStream(xmlPath);
             Scanner scanner = new Scanner(xml)) {

            return scanner
                    .findAll("<resumptionToken[^>]*>([^<]+)</resumptionToken>")
                    .map(match -> match.group(1))
                    .findFirst();
        }
    }

}
