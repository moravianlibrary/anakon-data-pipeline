package cz.trinera.anakon.data_importer.legacy.infra.aleph;


import org.apache.http.client.utils.URIBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AlephHttpClient {

    private final HttpClient httpClient;

    public static final URI BASE_URL = URI.create("https://aleph.nkp.cz/");

    public AlephHttpClient() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public InputStream downloadFull(String set) throws URISyntaxException, IOException, InterruptedException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath(String.format("/data/%s.xml.gz", set.toLowerCase()))
                .build();

        return fetch(uri);
    }

    public InputStream listRecords(String set) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("set", set)
                .setParameter("metadataPrefix", "marc21")
                .build();

        return fetch(uri);
    }

    public InputStream listRecords(String set, LocalDateTime from) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("set", set)
                .setParameter("metadataPrefix", "marc21")
                .setParameter("from", from.format(DateTimeFormatter.ISO_DATE))
                .build();

        return fetch(uri);
    }

    public InputStream listNextRecords(String resumptionToken) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("resumptionToken", resumptionToken)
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
