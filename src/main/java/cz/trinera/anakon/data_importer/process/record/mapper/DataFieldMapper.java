package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.field.Subfield;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import org.xbib.marc.MarcField;

import java.util.List;

public class DataFieldMapper {

    public DataField map(MarcField marcField) {
        String tag = "df_" + marcField.getTag();
        Character ind1 = readIndicator(marcField, 0);
        Character ind2 = readIndicator(marcField, 1);
        List<Subfield> subfields = marcField.getSubfields().stream().map(this::mapSubfield).toList();
        return new DataField(tag, ind1, ind2, subfields);
    }

    private Character readIndicator(MarcField marcField, int index) {
        char indicator = marcField.getIndicator().charAt(index);
        if (Character.isSpaceChar(indicator)) return null;
        return indicator;
    }

    public Subfield mapSubfield(MarcField.Subfield marcField) {
        char code = marcField.getId().charAt(0);
        String value = marcField.getValue();
        return new Subfield(code, value);
    }
}
