package cz.trinera.anakon.data_importer.infra.aleph;

import org.apache.http.client.utils.URIBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AlephHttpClient {

    private final HttpClient client;

    public static final URI BASE_URL = URI.create("https://aleph.nkp.cz/");

    public AlephHttpClient() {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String listRecords(String set) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("set", set)
                .setParameter("metadataPrefix", "marc21")
                .build();

        System.out.println(uri);

        return fetch(uri);
    }

    public String listRecords(String set, LocalDateTime from) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("set", set)
                .setParameter("metadataPrefix", "marc21")
                .setParameter("from", from.format(DateTimeFormatter.ISO_DATE))
                .build();

        return fetch(uri);
    }

    public String listNextRecords(String resumptionToken) throws IOException, InterruptedException, URISyntaxException {
        URI uri = new URIBuilder(BASE_URL)
                .setPath("/OAI")
                .setParameter("verb", "ListRecords")
                .setParameter("resumptionToken", resumptionToken)
                .build();

        return fetch(uri);
    }

    private String fetch(URI url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(url)
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("HTTP Error " + response.statusCode());
        }
        return response.body();
    }

}
