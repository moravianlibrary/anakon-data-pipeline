package cz.trinera.anakon.data_importer.legacy.marc;

import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticDeleter;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

@Slf4j
public class MarcDeleter {

    private final ElasticDeleter deleter;
    private final String library;
    private final String base;

    public MarcDeleter(ElasticDeleter deleter, String library, String base) {
        this.deleter = deleter;
        this.library = library;
        this.base = base;
    }

    public void processDir(Path inputDir) throws IOException {
        log.debug("Processing files in {}", inputDir);

        File[] files = Objects.requireNonNull(inputDir.toFile().listFiles((_, _) -> true));
        Arrays.sort(files, Comparator.comparingInt(f -> Integer.parseInt(f.getName().replaceAll("[^0-9]", ""))));

        for (File file : files) {
            processFile(file.toPath());
        }
    }

    public void processFile(Path inputFile) throws IOException {
        log.debug("Processing file {}", inputFile);

        BufferedReader br = new BufferedReader(new FileReader(inputFile.toFile()));
        for (String line = br.readLine(); line != null; line = br.readLine()) {
            String id = Utils.makeId(library, base, line);
            deleter.deleteById(id);
        }
    }

}
