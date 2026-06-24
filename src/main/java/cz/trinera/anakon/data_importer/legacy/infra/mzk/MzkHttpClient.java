package cz.trinera.anakon.data_importer.legacy.infra.mzk;


import org.apache.http.client.utils.URIBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class MzkHttpClient {

    private final HttpClient httpClient;

    public static final URI BASE_URL = URI.create("http://aleph.mzk.cz/");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public MzkHttpClient() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public InputStream downloadFull(LocalDate date) throws URISyntaxException, IOException, InterruptedException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath(String.format("/export/anakon/export-v-iso-%s.tar.gz", date.format(DATE_FORMAT)))
                .build();

        return fetch(uri);
    }

    public InputStream downloadUpdate(LocalDate date) throws URISyntaxException, IOException, InterruptedException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath(String.format("/export/anakon/export-akt-iso-%s.tar.gz", date.format(DATE_FORMAT)))
                .build();

        return fetch(uri);
    }

    private InputStream fetch(URI url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(url)
                .GET()
                .build();

        HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

        if (response.statusCode() != 200) {
            try (InputStream body = response.body()) {
                throw new RuntimeException("HTTP request to " + url + " failed with status code " + response.statusCode() + "\nBody: " + new String(body.readAllBytes()));
            }
        }
        return response.body();
    }

}
