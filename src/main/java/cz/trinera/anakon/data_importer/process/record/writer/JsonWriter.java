package cz.trinera.anakon.data_importer.process.record.writer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SequenceWriter;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.Record;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class JsonWriter {

    private final ProcessContext context;

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .build();

    public void writeLine(Record record) throws IOException {

        Path targetPath = context.getOutputDirectory().resolve(context.getSourceFile().getFileName() + ".jsonl");
        Files.createDirectories(targetPath.getParent());

        try (
                BufferedWriter bufferedWriter = Files.newBufferedWriter(targetPath, StandardCharsets.UTF_8);
                SequenceWriter seqWriter = mapper.writer()
                        .withRootValueSeparator("\n")
                        .writeValues(bufferedWriter)
        ) {
            seqWriter.write(record);
        }
    }
}
