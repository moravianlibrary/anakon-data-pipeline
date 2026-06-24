package cz.trinera.anakon.data_importer.download.aleph;

import cz.trinera.anakon.data_importer.download.DownloadFailedException;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.apache.http.HttpStatus;
import org.apache.http.client.utils.URIBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class AlephHttpClient {

    private final HttpClient httpClient;

    public Path listRecords(URI baseUrl, String set, LocalDateTime from, Path destinationFile) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(baseUrl)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("set", set)
                .setParameter("metadataPrefix", "marc21")
                .setParameter("from", from.format(DateTimeFormatter.ISO_DATE))
                .build();

        return fetch(uri, destinationFile);
    }

    public Path listNextRecords(URI baseUrl, String resumptionToken, Path destinationFile) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(baseUrl)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("resumptionToken", resumptionToken)
                .build();

        return fetch(uri, destinationFile);
    }

    private Path fetch(URI url, Path destinationFile) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(url)
                .GET()
                .build();

        Files.createDirectories(destinationFile.getParent());
        HttpResponse<Path> response = httpClient.send(request, HttpResponse.BodyHandlers.ofFile(destinationFile));

        if (response.statusCode() != HttpStatus.SC_OK) {
            throw new DownloadFailedException("Download failed with HTTP " + response.statusCode());
        }

        return response.body();
    }

}
