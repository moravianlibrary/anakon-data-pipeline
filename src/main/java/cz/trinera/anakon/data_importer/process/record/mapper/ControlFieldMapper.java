package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import org.xbib.marc.MarcField;

public class ControlFieldMapper {

    public ControlField map(MarcField marcField) {
        String tag = "cf_" + marcField.getTag();
        String value = marcField.getValue();
        return new ControlField(tag, value);
    }

}
