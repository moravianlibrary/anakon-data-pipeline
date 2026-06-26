package cz.trinera.anakon.data_importer.common.marc;

import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.io.InformationSeparator;

@Slf4j
public class Iso2709Validator {

    public void validate(byte[] bytes) {
        long record = 1;

        for (int i = 0; i < bytes.length - 1; i++) {
            if (bytes[i] == InformationSeparator.GS) {
                record++;
                continue;
            }

            if (bytes[i] == InformationSeparator.US && bytes[i + 1] == InformationSeparator.RS) {
                log.warn(
                    "Record {}: empty subfield delimiter (US immediately followed by RS) at byte {}",
                    record,
                    i
                );
            }

            if (bytes[i] == InformationSeparator.US && bytes[i + 1] == InformationSeparator.GS) {
                log.warn(
                    "Record {}: empty subfield delimiter (US immediately followed by GS) at byte {}",
                    record,
                    i
                );
            }
        }
    }

}