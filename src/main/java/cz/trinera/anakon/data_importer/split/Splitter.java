package cz.trinera.anakon.data_importer.split;

import cz.trinera.anakon.data_importer.common.marc.parser.MarcParser;
import cz.trinera.anakon.data_importer.common.marc.parser.MarcParsers;
import cz.trinera.anakon.data_importer.split.writer.MarcWriterFactory;
import cz.trinera.anakon.data_importer.split.writer.SplitWriter;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Splitter {

    private final MarcParsers parsers;

    public void splitFile(Path inputFile, Path outputDir, int recordsPerFile) throws IOException {
        log.debug("Splitting file {}. Each file will have {} records", inputFile, recordsPerFile);

        if (inputFile.toFile().isDirectory()) {
            throw new IllegalArgumentException("Input file must be a regular file");
        }

        Files.createDirectories(outputDir);

        try (SplitWriter splittingListener = createSplitWriter(inputFile, outputDir, recordsPerFile);
             InputStream inputStream = Files.newInputStream(inputFile)) {

            MarcParser marcParser = parsers.getParserForFile(inputFile);
            marcParser.parse(inputStream, splittingListener);
        }
    }

    private static SplitWriter createSplitWriter(Path inputFile, Path outputDir, int recordsPerFile) {
        String outputPattern = outputDir.resolve(inputFile.getFileName() + "_p%d.m21").toString();
        MarcWriterFactory writerFactory = new MarcWriterFactory(outputPattern);
        return new SplitWriter(recordsPerFile, writerFactory);
    }

}
