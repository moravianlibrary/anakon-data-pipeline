package cz.trinera.anakon.data_importer.download;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.net.http.HttpResponse.BodyHandlers;

@Slf4j
public class Downloader {

    HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public Path downloadFile(URI url, Path destinationPath) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(url)
                .GET()
                .build();

        Files.createDirectories(destinationPath.getParent());
        HttpResponse<Path> response = client.send(request, BodyHandlers.ofFile(destinationPath));

        if (response.statusCode() >= 400) {
            throw new RuntimeException("Download failed with HTTP " + response.statusCode());
        }

        return response.body();
    }

}
