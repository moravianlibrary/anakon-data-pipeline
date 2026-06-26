package cz.trinera.anakon.data_importer.split.writer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcWriter;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Slf4j
@RequiredArgsConstructor
public class MarcWriterFactory {

    private final String filenamePattern;

    public MarcWriter create(int index) throws IOException {
        Path filename = Paths.get(String.format(filenamePattern, index));
        Files.createDirectories(filename.getParent());
        OutputStream outputStream = new MarcSanitizingOutputStream(
                Files.newOutputStream(
                        filename,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING
                )
        );

        log.debug("Creating new file {}", filename);
        return new MarcWriter(outputStream, StandardCharsets.UTF_8);
    }

}
