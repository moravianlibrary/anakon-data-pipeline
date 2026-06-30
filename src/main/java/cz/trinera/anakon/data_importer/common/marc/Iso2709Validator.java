package cz.trinera.anakon.data_importer.common.marc;

import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.io.InformationSeparator;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

@Slf4j
public class Iso2709Validator {

    public void validate(byte[] bytes) {
        long record = 1;

        for (int i = 0; i < bytes.length - 1; i++) {
            if (bytes[i] == InformationSeparator.GS) {
                record++;
                continue;
            }

            if (bytes[i] == InformationSeparator.US && bytes[i + 1] == InformationSeparator.RS) {
                log.warn(
                    "Record {}: empty subfield delimiter (US immediately followed by RS) at byte {}",
                    record,
                    i
                );
            }

            if (bytes[i] == InformationSeparator.US && bytes[i + 1] == InformationSeparator.GS) {
                log.warn(
                    "Record {}: empty subfield delimiter (US immediately followed by GS) at byte {}",
                    record,
                    i
                );
            }
        }
    }

    /**
     * Wraps the stream so validation warnings are emitted as bytes flow through,
     * avoiding the need to buffer the entire file in memory.
     */
    public InputStream wrap(InputStream in) {
        return new FilterInputStream(in) {
            private long record = 1;
            private int prevByte = -1;

            @Override
            public int read() throws IOException {
                int b = super.read();
                if (b != -1) check(b);
                return b;
            }

            @Override
            public int read(byte[] buf, int off, int len) throws IOException {
                int n = super.read(buf, off, len);
                if (n > 0) {
                    for (int i = 0; i < n; i++) check(buf[off + i] & 0xFF);
                }
                return n;
            }

            private void check(int b) {
                if (prevByte == InformationSeparator.US) {
                    if (b == InformationSeparator.RS) {
                        log.warn("Record {}: empty subfield delimiter (US immediately followed by RS)", record);
                    } else if (b == InformationSeparator.GS) {
                        log.warn("Record {}: empty subfield delimiter (US immediately followed by GS)", record);
                    }
                }
                if (b == InformationSeparator.GS) record++;
                prevByte = b;
            }
        };
    }

}