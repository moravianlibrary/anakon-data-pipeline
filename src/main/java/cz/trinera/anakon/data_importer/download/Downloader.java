package cz.trinera.anakon.data_importer.download;

import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpStatus;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.net.http.HttpResponse.BodyHandlers;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Downloader {

    private final HttpClient httpClient;

    public Path downloadFile(URI url, Path destinationPath) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(url)
                .GET()
                .build();

        Files.createDirectories(destinationPath.getParent());
        HttpResponse<Path> response = httpClient.send(request, BodyHandlers.ofFile(destinationPath));

        if (response.statusCode() != HttpStatus.SC_OK) {
            throw new DownloadFailedException("Download failed with HTTP " + response.statusCode());
        }

        return response.body();
    }

}
