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
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Processor {

    private final MarcParsers parsers;
    private final RecordProcessor recordProcessor;

    public ProcessResult processDirectory(Path inputDir, ProcessContext context) throws IOException {
        File[] files = Objects.requireNonNull(inputDir.toFile().listFiles((_, _) -> true));
        Arrays.sort(files, Comparator.comparing(f -> {
            String digits = f.getName().replaceAll("[^0-9]", "");
            return digits.isEmpty() ? BigInteger.ZERO : new BigInteger(digits);
        }));

        ProcessResult total = ProcessResult.empty();
        for (File file : files) {
            total = total.merge(processFile(file.toPath(), context));
        }
        return total;
    }

    public ProcessResult processFile(Path inputFile, ProcessContext context) throws IOException {
        log.debug("Processing file {}.", inputFile);

        context = context.withSourceFile(inputFile);

        AtomicReference<ProcessResult> result = new AtomicReference<>(ProcessResult.empty()); // we need to return a value form processRecord

        try (InputStream inputStream = Files.newInputStream(inputFile)) {
            MarcParser marcParser = parsers.getParserForFile(inputFile);
            marcParser.parse(inputStream, processRecord(context, result));
        }

        return result.get();
    }

    private InlineMarcRecordListener processRecord(ProcessContext context, AtomicReference<ProcessResult> result) {
        return record -> result.updateAndGet(current -> current.merge(recordProcessor.record(record, context)));
    }
}
