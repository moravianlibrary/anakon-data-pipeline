package cz.trinera.anakon.data_importer.legacy.marc.indexer;

import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.marc.MarcRecordListener;
import cz.trinera.anakon.data_importer.legacy.marc.split.MarcExtendedContentHandler;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.xbib.marc.Marc;
import org.xbib.marc.xml.MarcContentHandler;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

import static org.xbib.marc.MarcXchangeConstants.BIBLIOGRAPHIC_TYPE;
import static org.xbib.marc.MarcXchangeConstants.MARCXCHANGE_FORMAT;

@Slf4j
public class MarcIndexer {

    private final MarcRecordIndexer recordIndexer;

    public MarcIndexer(MarcRecordIndexer recordIndexer) {
        this.recordIndexer = recordIndexer;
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

        MarcContentHandler handler = new MarcContentHandler()
                .setMarcRecordListener((MarcRecordListener) record -> {
                    try (var _ = MDC.putCloseable("record", Utils.extractRecordId(record))) {
                        recordIndexer.processRecord(record, inputFile.getFileName().toString());
                    }
                });

        if (Utils.isXmlFile(inputFile)) {
            indexXmlFile(inputFile, handler);
        } else {
            indexBinaryFile(inputFile, handler);
        }
    }

    private void indexXmlFile(Path inputFile, MarcContentHandler writer) throws IOException {
        log.debug("Detected xml file {}", inputFile);

        Marc marc = Marc.builder()
                .setInputStream(Files.newInputStream(inputFile))
                .setMarcListener(new MarcExtendedContentHandler()
                        .setFormat(MARCXCHANGE_FORMAT)
                        .setType(BIBLIOGRAPHIC_TYPE)
                        .setMarcRecordListener(writer)
                )
                .build();

        marc.xmlReader().parse();
    }

    private static void indexBinaryFile(Path inputFile, MarcContentHandler writer) throws IOException {
        log.debug("Detected binary file {}", inputFile);

        Marc marc = Marc.builder()
                .setInputStream(Files.newInputStream(inputFile))
                .setMarcListener(writer)
                .build();

        marc.writeCollection();
    }

}
