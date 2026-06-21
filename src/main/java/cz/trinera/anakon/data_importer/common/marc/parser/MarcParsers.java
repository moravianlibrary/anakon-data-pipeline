package cz.trinera.anakon.data_importer.common.marc.parser;

import jakarta.inject.Inject;

import java.nio.file.Path;
import java.util.Set;

public class MarcParsers {

    private final Set<MarcParser> parsers;

    @Inject
    public MarcParsers(Set<MarcParser> parsers) {
        this.parsers = parsers;
    }

    public MarcParser getParserForFile(Path file) {
        return parsers.stream()
                .filter(parser -> parser.supports(file))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No supported parser found for file: " + file));

    }

}
