package cz.trinera.anakon.data_importer.process.record.validate;

import org.xbib.marc.MarcRecord;

public class Validator {

    public Issues validate(MarcRecord marcRecord) {
        return new Issues();
    }

}
