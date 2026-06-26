package cz.trinera.anakon.data_importer.legacy.marc.split;

import cz.trinera.anakon.data_importer.legacy.Utils;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.*;
import org.xbib.marc.xml.MarcContentHandler;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.xbib.marc.MarcXchangeConstants.BIBLIOGRAPHIC_TYPE;
import static org.xbib.marc.MarcXchangeConstants.MARCXCHANGE_FORMAT;

@Slf4j
public class MarcSplitter {

    private final boolean dryRun;

    public MarcSplitter(boolean dryRun) {
        this.dryRun = dryRun;
    }

    public void splitFile(Path inputFile, Path outputDir, int recordsPerFile) throws IOException {
        log.debug("Splitting file {}. Each file will have {} records", inputFile, recordsPerFile);

        Files.createDirectories(outputDir);
        String pattern = outputDir.resolve(inputFile.getFileName() + "_bulk%d.m21").toString();

        try (SplittingMarcWriter writer = new SplittingMarcWriter(pattern, recordsPerFile, dryRun)) {
            if (Utils.isXmlFile(inputFile)) {
                splitXmlFile(inputFile, writer);
            } else {
                splitBinaryFile(inputFile, writer);
            }
        }
    }

    private void splitXmlFile(Path inputFile, MarcContentHandler writer) throws IOException {
        log.debug("Detected xml file {}", inputFile);

        Marc marc = Marc.builder()
                .setInputStream(Files.newInputStream(inputFile))
                .setContentHandler(new MarcExtendedContentHandler()
                        .setFormat(MARCXCHANGE_FORMAT)
                        .setType(BIBLIOGRAPHIC_TYPE)
                        .setMarcRecordListener(writer)
                )
                .build();

        marc.xmlReader().parse();
    }

    private static void splitBinaryFile(Path inputFile, MarcContentHandler writer) throws IOException {
        log.debug("Detected binary file {}", inputFile);

        Marc marc = Marc.builder()
                .setInputStream(Files.newInputStream(inputFile))
                .setMarcRecordListener(writer)
                .build();

        marc.writeRecords();
    }

}