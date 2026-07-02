package cz.trinera.anakon.data_importer.split.writer;

import lombok.SneakyThrows;
import org.xbib.marc.MarcRecord;
import org.xbib.marc.MarcRecordListener;
import org.xbib.marc.MarcWriter;

import java.io.IOException;

public class SplitWriter implements MarcRecordListener, AutoCloseable {

    private final int recordsPerFile;
    private final MarcWriterFactory writerFactory;

    private MarcWriter currentWriter;

    private int fileIndex = 1;
    private int recordsInCurrentFile = 0;

    public SplitWriter(int recordsPerFile, MarcWriterFactory writerFactory) {
        this.recordsPerFile = recordsPerFile;
        this.writerFactory = writerFactory;

        rotateWriter();
    }

    @Override
    public void beginCollection() {
        if (currentWriter != null) {
            currentWriter.beginCollection();
        }
    }

    @Override
    public void record(MarcRecord record) {
        if (recordsInCurrentFile >= recordsPerFile) {
            rotateWriter();
            recordsInCurrentFile = 0;
        }

        currentWriter.record(record);
        recordsInCurrentFile++;
    }

    @Override
    public void endCollection() {
        if (currentWriter != null) {
            currentWriter.endCollection();
        }
    }

    @SneakyThrows(IOException.class)
    private void rotateWriter() {
        if (currentWriter != null) {
            currentWriter.endCollection();
            closeWriter();
        }
        currentWriter = writerFactory.create(fileIndex++);
        currentWriter.beginCollection();
    }

    @Override
    public void close() {
        closeWriter();
    }

    @SneakyThrows(IOException.class)
    private void closeWriter() {
        if (currentWriter == null)
            return;
        currentWriter.flush();
        currentWriter.close();
        currentWriter = null;
    }
}