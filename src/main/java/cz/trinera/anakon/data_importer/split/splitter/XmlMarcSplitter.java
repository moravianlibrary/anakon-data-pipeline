package cz.trinera.anakon.data_importer.split.splitter;

import cz.trinera.anakon.data_importer.legacy.marc.split.MarcExtendedContentHandler;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcRecordListener;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.xbib.marc.MarcXchangeConstants.BIBLIOGRAPHIC_TYPE;
import static org.xbib.marc.MarcXchangeConstants.MARCXCHANGE_FORMAT;

@RequiredArgsConstructor
public class XmlMarcSplitter extends MarcSplitter {

    @Override
    protected void configureBuilder(Marc.Builder builder, MarcRecordListener nextListener) {
        builder.setContentHandler(new MarcExtendedContentHandler()
                .setFormat(MARCXCHANGE_FORMAT)
                .setType(BIBLIOGRAPHIC_TYPE)
                .setMarcRecordListener(nextListener));
    }

    @Override
    protected void executeParse(Marc marc) throws IOException {
        marc.xmlReader().parse();
    }

    @Override
    public boolean supports(Path inputFile) throws IOException {
        String mime = Files.probeContentType(inputFile);
        if ("application/xml".equals(mime) || "text/xml".equals(mime))
            return true;
        return inputFile.getFileName().endsWith(".xml");
    }


}
