package cz.trinera.anakon.data_importer.split.splitter;

import cz.trinera.anakon.data_importer.split.writer.MarcWriterFactory;
import cz.trinera.anakon.data_importer.split.writer.SplitWriter;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcRecordListener;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public abstract class MarcSplitter {

    public void split(Path inputFile, Path outputDir, int recordsPerFile) throws IOException {
        SplitWriter splittingListener = createSplitWriter(inputFile, outputDir, recordsPerFile);

        try (InputStream inputStream = Files.newInputStream(inputFile)) {
            Marc.Builder builder = Marc.builder().setInputStream(inputStream);
            configureBuilder(builder, splittingListener);

            Marc marc = builder.build();
            executeParse(marc);
        }
    }

    private static SplitWriter createSplitWriter(Path inputFile, Path outputDir, int recordsPerFile) {
        String outputPattern = outputDir.resolve(inputFile.getFileName() + "_p%d.m21").toString();
        MarcWriterFactory writerFactory = new MarcWriterFactory(outputPattern);
        return new SplitWriter(recordsPerFile, writerFactory);
    }

    protected abstract void configureBuilder(Marc.Builder builder, MarcRecordListener nextListener);

    protected abstract void executeParse(Marc marc) throws IOException;

    public abstract boolean supports(Path inputFile) throws IOException;

}
