package cz.trinera.anakon.data_importer.download;

import cz.trinera.anakon.data_importer.common.http.DirectoryDownloadHandler;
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

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Downloader {

    private final HttpClient httpClient;

    public Path downloadFile(URI url, Path destinationDir) throws IOException, InterruptedException {
        if (destinationDir.toFile().isFile()) {
            throw new IllegalArgumentException("Destination "+ destinationDir +" must be a directory");
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(url)
                .GET()
                .build();

        Files.createDirectories(destinationDir);
        HttpResponse<Path> response = httpClient.send(request, DirectoryDownloadHandler.of(destinationDir, url));

        if (response.statusCode() != HttpStatus.SC_OK) {
            throw new DownloadFailedException(String.format("Download of %s failed with HTTP %d", url, response.statusCode()));
        }

        return response.body();
    }

}
