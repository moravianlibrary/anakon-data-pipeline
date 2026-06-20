package cz.trinera.anakon.data_importer.download.archive;

import org.junit.jupiter.api.Test;

public class FileNotFoundTest {

    @Test
    void fileNotFound() {
        throw new RuntimeException("handle file not found exceptions thruoughout the app :D");
    }

}
