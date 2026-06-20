package cz.trinera.anakon.data_importer.legacy.marc.indexer;

import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcFieldValidator;
import org.xbib.marc.MarcRecord;
import org.xbib.marc.StrictMarcFieldValidator;

@Slf4j
public class MarcValidator {

    MarcFieldValidator validator =  new StrictMarcFieldValidator();

    public boolean isValid(MarcRecord record) {
        boolean isValid = true;

        var id = record.getFields("001");

        if (id.isEmpty()) {
            log.warn("Record without control field 001, cannot create unique id");
            isValid = false;
        }

        if (id.size() > 1) {
            log.warn("Record with multip-le control field 001, cannot create unique id");
            isValid = false;
        }

        for (MarcField marcField : record.getFields()) {
            if (!marcField.isValid()) {
                log.warn("ID: {} - Marc field {} is not valid", id.getFirst().getValue(), marcField);
                isValid = false;

            }

            for (MarcField.Subfield subfield : marcField.getSubfields()) {
                if (subfield.getId().trim().isEmpty()) {
                    log.warn("ID: {} - Subfield {} is not valid", id.getFirst().getValue(), subfield);
                    isValid = false;
                }
            }
        }

        return isValid;
    }

    public boolean isSubfieldIdValid(String subfieldId) {
        return validator.isSubfieldIdValid(subfieldId)
                && subfieldId.charAt(0) != ' ';
    }

}
