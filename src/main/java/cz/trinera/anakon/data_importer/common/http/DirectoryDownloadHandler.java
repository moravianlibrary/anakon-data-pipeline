package cz.trinera.anakon.data_importer.common.http;

import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A custom BodyHandler that downloads a file to a specific directory.
 * It automatically attempts to infer the filename from the HTTP headers,
 * falling back to the URL path, and finally a default name.
 */
@Slf4j
public class DirectoryDownloadHandler implements HttpResponse.BodyHandler<Path> {

    private static final String DEFAULT_FILENAME = "downloaded_file.tmp";
    private static final Pattern FILENAME_PATTERN = Pattern.compile("filename=\"?([^\";]+)\"?");

    private final Path targetDirectory;
    private final URI requestUri;

    public DirectoryDownloadHandler(Path targetDirectory, URI requestUri) {
        this.targetDirectory = targetDirectory;
        this.requestUri = requestUri;
    }

    public static DirectoryDownloadHandler of(Path targetDirectory, URI requestUri) {
        return new DirectoryDownloadHandler(targetDirectory, requestUri);
    }

    @Override
    public HttpResponse.BodySubscriber<Path> apply(HttpResponse.ResponseInfo responseInfo) {
        String filename = determineFilename(responseInfo);
        Path destination = targetDirectory.resolve(filename);

        log.debug("Determined filename: " + filename);
        return HttpResponse.BodySubscribers.ofFile(destination);
    }

    /**
     * Orchestrates the filename resolution strategy.
     */
    private String determineFilename(HttpResponse.ResponseInfo responseInfo) {
        return getFilenameFromHeader(responseInfo)
                .or(this::getFilenameFromUrl)
                .orElse(DEFAULT_FILENAME);
    }

    /**
     * Attempts to extract the filename from the Content-Disposition header.
     */
    private Optional<String> getFilenameFromHeader(HttpResponse.ResponseInfo responseInfo) {
        return responseInfo.headers().firstValue("Content-Disposition")
                .map(this::parseContentDisposition);
    }

    /**
     * Parses the Content-Disposition string using a Regex to find the filename.
     */
    private String parseContentDisposition(String headerValue) {
        Matcher matcher = FILENAME_PATTERN.matcher(headerValue);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /**
     * Attempts to extract the filename from the end of the URL path.
     */
    private Optional<String> getFilenameFromUrl() {
        String path = requestUri.getPath();
        if (path == null || path.isEmpty() || path.equals("/")) {
            return Optional.empty();
        }

        // Extract the last segment of the URI path
        String filename = Paths.get(path).getFileName().toString();
        return Optional.of(filename);
    }
}
