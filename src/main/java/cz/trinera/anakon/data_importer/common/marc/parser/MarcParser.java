package cz.trinera.anakon.data_importer.common.marc.parser;

import cz.trinera.anakon.data_importer.legacy.marc.MarcRecordListener;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

public interface MarcParser {

    void parse(InputStream inputStream, MarcRecordListener listener) throws IOException;

    boolean supports(Path inputFile);

}
