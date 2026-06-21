package cz.trinera.anakon.data_importer.common.marc.parser;

import cz.trinera.anakon.data_importer.legacy.marc.MarcRecordListener;
import org.xbib.marc.Marc;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class BinaryMarcParser implements MarcParser {

    @Override
    public void parse(InputStream inputStream, MarcRecordListener listener) throws IOException {
        Marc.Builder builder = Marc.builder().setInputStream(inputStream);

        builder.setMarcRecordListener(listener);

        Marc marc = builder.build();
        marc.writeCollection();
    }

    @Override
    public boolean supports(Path file) {
        try (InputStream iinputStream = Files.newInputStream(file)) {
            byte[] leader = new byte[24];
            int bytesRead = iinputStream.read(leader);

            // A valid MARC record must have at least a 24-byte leader
            if (bytesRead < 24) {
                return false;
            }

            // Positions 20-23 in a valid MARC21 binary record are always "4500"
            return leader[20] == '4' && leader[21] == '5' &&
                    leader[22] == '0' && leader[23] == '0';
        } catch (IOException e) {
            return false;
        }
    }

}
