package cz.trinera.anakon.data_importer.index;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class JsonLinesReader {

    private final ObjectMapper objectMapper;

    public List<Map<String, Object>> readFile(Path filePath) throws IOException {
        List<Map<String, Object>> lines = new ArrayList<>();

        try (InputStream inputStream = Files.newInputStream(filePath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                Map<String, Object> parsedLine = objectMapper.readValue(line, new TypeReference<>() {});
                lines.add(parsedLine);
            }

        }

        return lines;
    }

}
