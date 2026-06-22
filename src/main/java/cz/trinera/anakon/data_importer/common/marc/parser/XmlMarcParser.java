package cz.trinera.anakon.data_importer.common.marc.parser;

import cz.trinera.anakon.data_importer.legacy.marc.split.MarcExtendedContentHandler;
import lombok.SneakyThrows;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcListener;
import org.xbib.marc.MarcRecordListener;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.xbib.marc.MarcXchangeConstants.BIBLIOGRAPHIC_TYPE;
import static org.xbib.marc.MarcXchangeConstants.MARCXCHANGE_FORMAT;

public class XmlMarcParser implements MarcParser {

    @Override
    public void parse(InputStream inputStream, MarcListener listener) throws IOException {
        Marc.Builder builder = Marc.builder().setInputStream(inputStream);

        builder.setContentHandler(new MarcExtendedContentHandler()
                .setFormat(MARCXCHANGE_FORMAT)
                .setType(BIBLIOGRAPHIC_TYPE)
                .setMarcListener(listener));

        Marc marc = builder.build();
        marc.xmlReader().parse();
    }

    @Override
    public void parse(InputStream inputStream, MarcRecordListener listener) throws IOException {
        Marc.Builder builder = Marc.builder().setInputStream(inputStream);

        builder.setContentHandler(new MarcExtendedContentHandler()
                .setFormat(MARCXCHANGE_FORMAT)
                .setType(BIBLIOGRAPHIC_TYPE)
                .setMarcRecordListener(listener));

        Marc marc = builder.build();
        marc.xmlReader().parse();
    }

    @Override
    @SneakyThrows(IOException.class)
    public boolean supports(Path file) {
        try (InputStream inputStream = Files.newInputStream(file)) {
            byte[] buffer = new byte[512];
            int bytesRead = inputStream.read(buffer);

            if (bytesRead == -1) {
                return false;
            }

            String header = new String(buffer, 0, bytesRead, StandardCharsets.UTF_8);
            return header.contains("<?xml") ||
                    header.contains("<collection") ||
                    header.contains("<record");
        }
    }

}
