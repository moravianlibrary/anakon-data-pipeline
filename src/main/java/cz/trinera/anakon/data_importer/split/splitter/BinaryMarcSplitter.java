package cz.trinera.anakon.data_importer.split.splitter;

import lombok.SneakyThrows;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcRecordListener;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class BinaryMarcSplitter extends MarcSplitter {

    @Override
    protected void configureBuilder(Marc.Builder builder, MarcRecordListener nextListener) {
        builder.setMarcRecordListener(nextListener);
    }

    @Override
    protected void executeParse(Marc marc) throws IOException {
        marc.writeRecords();
    }

    @Override
    @SneakyThrows(FileNotFoundException.class)
    public boolean supports(Path inputFile) throws IOException {
        byte[] leader = new byte[24];

        try (FileInputStream fis = new FileInputStream(inputFile.toFile())) {
            // A standard MARC record must have at least a 24-byte leader
            if (fis.read(leader) == 24) {
                String leaderStr = new String(leader, StandardCharsets.US_ASCII);

                // Position 6 is the Record Type ('z' = Authority)
                // Positions 20-23 are always "4500" in MARC21
                if (leaderStr.charAt(6) == 'z' && leaderStr.startsWith("4500", 20)) {
                    return true;
                }
            }
        }
        return false;
    }
}
