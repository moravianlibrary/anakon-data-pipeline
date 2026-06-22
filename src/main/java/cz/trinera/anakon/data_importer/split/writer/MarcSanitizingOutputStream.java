package cz.trinera.anakon.data_importer.split.writer;

import org.xbib.marc.io.InformationSeparator;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class MarcSanitizingOutputStream extends FilterOutputStream {

    private boolean isFirstByte = true;

    public MarcSanitizingOutputStream(OutputStream out) {
        super(out);
    }

    @Override
    public void write(int b) throws IOException {
        if (shouldDrop((byte) b)) {
            return;
        }
        super.write(b);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        int start = off;

        for (int i = off; i < off + len; i++) {
            if (shouldDrop(b[i])) {
                writeValidChunk(b, start, i);
                start = i + 1; // Shift the starting point past the dropped byte
            }
        }

        // Flush any remaining valid bytes at the end of the array
        writeValidChunk(b, start, off + len);
    }

    /**
     * Determines whether a specific byte should be omitted from the output stream.
     * Evaluates leading GS characters and all FS characters.
     */
    private boolean shouldDrop(byte currentByte) {
        if (isFirstByte) {
            isFirstByte = false;
            if (currentByte == InformationSeparator.GS) {
                return true;
            }
        }

        return currentByte == InformationSeparator.FS;
    }

    /**
     * Writes a slice of the byte array to the underlying output stream,
     * provided the slice contains data.
     */
    private void writeValidChunk(byte[] b, int start, int end) throws IOException {
        int chunkLen = end - start;
        if (chunkLen > 0) {
            out.write(b, start, chunkLen);
        }
    }
}