package cz.trinera.anakon.data_importer.process;

import cz.trinera.anakon.data_importer.common.marc.InlineMarcRecordListener;
import cz.trinera.anakon.data_importer.common.marc.parser.MarcParser;
import cz.trinera.anakon.data_importer.common.marc.parser.MarcParsers;
import cz.trinera.anakon.data_importer.process.record.RecordProcessor;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Processor {

    private final MarcParsers parsers;
    private final RecordProcessor recordProcessor;

    public void processDirectory(Path inputDir, ProcessContext context) throws IOException {
        File[] files = Objects.requireNonNull(inputDir.toFile().listFiles((_, _) -> true));
        Arrays.sort(files, Comparator.comparing(f -> {
            String digits = f.getName().replaceAll("[^0-9]", "");
            return digits.isEmpty() ? BigInteger.ZERO : new BigInteger(digits);
        }));

        for (File file : files) {
            processFile(file.toPath(), context);
        }
    }

    public void processFile(Path inputFile, ProcessContext context) throws IOException {
        log.debug("Processing file {}.", inputFile);

        context = context.withSourceFile(inputFile);

        try (InputStream inputStream = Files.newInputStream(inputFile)) {
            MarcParser marcParser = parsers.getParserForFile(inputFile);
            marcParser.parse(inputStream, processRecord(context));
        }
    }

    private InlineMarcRecordListener processRecord(ProcessContext context) {
        return record -> recordProcessor.record(record, context);
    }
}
