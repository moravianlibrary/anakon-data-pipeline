package cz.trinera.anakon.data_importer.common.marc.parser;

import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.util.Set;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class MarcParsers {

    private final Set<MarcParser> parsers;

    public MarcParser getParserForFile(Path file) {
        return parsers.stream()
                .filter(parser -> parser.supports(file))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No supported parser found for file: " + file));

    }

}
