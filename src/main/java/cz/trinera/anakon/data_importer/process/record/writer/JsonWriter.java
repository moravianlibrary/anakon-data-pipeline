package cz.trinera.anakon.data_importer.process.record.writer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SequenceWriter;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.Record;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class JsonWriter implements AutoCloseable {

    private Path currentPath = null;
    private SequenceWriter writer = null;

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .build();

    public void writeLine(Record record, ProcessContext context) throws IOException {
        Path targetPath = context.outputDirectory().resolve(context.sourceFile().getFileName() + ".jsonl");
        Files.createDirectories(targetPath.getParent());

        if (writer == null || !targetPath.equals(currentPath)) {
            if (writer != null) {
                writer.close();
            }

            Writer fileWriter = Files.newBufferedWriter(targetPath, StandardCharsets.UTF_8);
            writer = mapper.writer().withRootValueSeparator("\n").writeValues(fileWriter);

            currentPath = targetPath;
        }

        writer.write(record);
    }

    @Override
    public void close() throws Exception {
        writer.close();
    }
}
