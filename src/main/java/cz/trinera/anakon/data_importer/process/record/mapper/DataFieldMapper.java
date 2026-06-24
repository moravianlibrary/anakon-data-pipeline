package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.field.Subfield;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import org.xbib.marc.MarcField;

import java.util.List;

public class DataFieldMapper {

    public DataField map(MarcField marcField) {
        String tag = "df" + marcField.getTag();
        char ind1 = marcField.getIndicator().charAt(0);
        char ind2 = marcField.getIndicator().charAt(1);
        List<Subfield> subfields = marcField.getSubfields().stream().map(this::mapSubfield).toList();
        return new DataField(tag, ind1, ind2, subfields);
    }

    public Subfield mapSubfield(MarcField.Subfield marcField) {
        char code = marcField.getId().charAt(0);
        String value = marcField.getValue();
        return new Subfield(code, value);
    }
}
