package cz.trinera.anakon.data_importer.common.marc.parser;

import cz.trinera.anakon.data_importer.common.marc.Iso2709Validator;
import lombok.SneakyThrows;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcListener;
import org.xbib.marc.MarcRecordListener;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class BinaryMarcParser implements MarcParser {

    private Iso2709Validator validator = new Iso2709Validator();

    @Override
    public void parse(InputStream inputStream, MarcListener listener) throws IOException {
        byte[] bytes = inputStream.readAllBytes();

        validator.validate(bytes);

        Marc.Builder builder = Marc.builder().setInputStream(new ByteArrayInputStream(bytes));

        builder.setMarcListener(listener);

        Marc marc = builder.build();
        marc.writeCollection();
    }

    @Override
    public void parse(InputStream inputStream, MarcRecordListener listener) throws IOException {
        byte[] bytes = inputStream.readAllBytes();

        validator.validate(bytes);

        Marc.Builder builder = Marc.builder().setInputStream(new ByteArrayInputStream(bytes));

        builder.setMarcRecordListener(listener);

        Marc marc = builder.build();
        marc.writeRecords();
    }

    @Override
    @SneakyThrows(IOException.class)
    public boolean supports(Path file) {
        try (InputStream inputStream = Files.newInputStream(file)) {
            byte[] leader = new byte[24];
            int bytesRead = inputStream.read(leader);

            // A valid MARC record must have at least a 24-byte leader
            if (bytesRead < 24) {
                return false;
            }

            // Positions 20-23 in a valid MARC21 binary record are always "4500"
            return leader[20] == '4' && leader[21] == '5' &&
                    leader[22] == '0' && leader[23] == '0';
        }
    }

}
