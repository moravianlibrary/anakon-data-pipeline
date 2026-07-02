package cz.trinera.anakon.data_importer.common.marc.parser;

import org.xbib.marc.MarcListener;
import org.xbib.marc.MarcRecordListener;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

public interface MarcParser {

    void parse(InputStream inputStream, MarcListener listener) throws IOException;

    void parse(InputStream inputStream, MarcRecordListener listener) throws IOException;

    boolean supports(Path inputFile);

}
