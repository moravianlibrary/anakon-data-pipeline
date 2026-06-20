package cz.trinera.anakon.data_importer.download;

public class DownloadFailedException extends RuntimeException {
    public DownloadFailedException(String message) {
        super(message);
    }
}
