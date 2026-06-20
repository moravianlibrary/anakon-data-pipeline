package cz.trinera.anakon.data_importer.split;

import cz.trinera.anakon.data_importer.split.splitter.MarcSplitter;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

@Slf4j
public class Splitter {

    @Inject
    private Set<MarcSplitter> splitters;

    public void splitFile(Path inputFile, Path outputDir, int recordsPerFile) throws IOException {
        log.info("Splitting file {}. Each file will have {} records", inputFile, recordsPerFile);

        for (MarcSplitter splitter : splitters) {
            if (splitter.supports(inputFile)) {
                splitter.split(inputFile, outputDir, recordsPerFile);
                return;
            }
        }
        throw new IllegalStateException("Unsupported file type");
    }

}
