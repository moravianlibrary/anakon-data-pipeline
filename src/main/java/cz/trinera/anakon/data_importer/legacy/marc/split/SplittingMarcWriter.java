package cz.trinera.anakon.data_importer.legacy.marc.split;

import cz.trinera.anakon.data_importer.legacy.marc.MarcRecordListener;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcRecord;
import org.xbib.marc.MarcWriter;
import org.xbib.marc.xml.MarcContentHandler;
import org.xml.sax.SAXException;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class SplittingMarcWriter extends MarcContentHandler implements AutoCloseable, MarcRecordListener {

    private final String fileNamePattern;
    private final AtomicInteger fileNameCounter = new AtomicInteger(0);

    private final int recordsPerFile;
    private final AtomicInteger recordCounter = new AtomicInteger(0);

    private MarcWriter currentWriter;
    private boolean dryRun;

    public SplittingMarcWriter(String fileNamePattern, int recordsPerFile, boolean dryRun) {
        this.fileNamePattern = fileNamePattern;
        this.recordsPerFile = recordsPerFile;
        this.dryRun = dryRun;
        rotateWriter();
    }

    @Override
    public void record(MarcRecord marcRecord) {
        if (recordCounter.incrementAndGet() >= recordsPerFile) {
            rotateWriter();
            recordCounter.set(0);
        }

        if (currentWriter != null) {
            currentWriter.record(marcRecord);
        }
    }

    @Override
    public void endElement(String uri, String localName, String qName) throws SAXException {
        super.endElement(uri, localName, qName);
    }

    @Override
    public void close() {
        if (currentWriter != null) {
            try {
                currentWriter.close();
            } catch (IOException ex) {
                log.error("Error closing writer", ex);
            }
        }
        currentWriter = null;
    }

    protected void rotateWriter() {
        closeCurrentWriter();

        try {
            String name = String.format(fileNamePattern, fileNameCounter.getAndIncrement());
            OutputStream outputStream = dryRun
                ? new BufferedOutputStream(new ByteArrayOutputStream())
                : Files.newOutputStream(Paths.get(name), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            log.debug("Creating new file {}", name);
            currentWriter = new MarcWriter(outputStream, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            log.error("Failed to construct next marc writer", ex);
        }
    }

    protected void closeCurrentWriter() {
        if (currentWriter != null) {
            if (dryRun) {
                log.info("[Dry run] Would write:\n{}", currentWriter);
            }

            try {
                currentWriter.close();
            } catch (IOException ex) {
                log.error("Error closing writer", ex);
            }
        }
        currentWriter = null;
    }
}
