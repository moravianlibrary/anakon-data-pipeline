package cz.trinera.anakon.data_importer.split.writer;

import cz.trinera.anakon.data_importer.legacy.marc.MarcRecordListener;
import lombok.SneakyThrows;
import org.xbib.marc.MarcRecord;
import org.xbib.marc.MarcWriter;

import java.io.IOException;

public class SplitWriter implements MarcRecordListener, AutoCloseable {

    private final int recordsPerFile;
    private final MarcWriterFactory writerFactory;

    private MarcWriter currentWriter;

    private int fileIndex = 1;
    private int recordsInCurrentFile;

    public SplitWriter(int recordsPerFile, MarcWriterFactory writerFactory) {
        this.recordsPerFile = recordsPerFile;
        this.writerFactory = writerFactory;

        rotateWriter();
    }

    @Override
    public void record(MarcRecord record) {
        currentWriter.record(record);

        if (++recordsInCurrentFile == recordsPerFile) {
            rotateWriter();
            recordsInCurrentFile = 0;
        }
    }

    @SneakyThrows(IOException.class)
    private void rotateWriter() {
        closeWriter();
        currentWriter = writerFactory.create(fileIndex++);
    }

    @Override
    public void close() {
        closeWriter();
    }

    @SneakyThrows(IOException.class)
    private void closeWriter() {
        if (currentWriter == null)
            return;
        currentWriter.close();
        currentWriter = null;
    }
}