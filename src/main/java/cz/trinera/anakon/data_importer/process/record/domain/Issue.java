package cz.trinera.anakon.data_importer.process.record.domain;

import org.xbib.marc.MarcField;

public record Issue(
        String code,
        String message,
        String value,
        String fieldId
) {

    public static Issue fromControlField(IssueType type, MarcField field) {
        return new Issue(type.name(), type.getMessage(), field.toString(), "cf_" + field.getTag());
    }

    public static Issue fromDataField(IssueType type, MarcField field) {
        return new Issue(type.name(), type.getMessage(), field.toString(), "df_" + field.getTag());
    }

    public static Issue fromDataField(IssueType type, MarcField field, MarcField.Subfield subfield) {
        return new Issue(type.name(), type.getMessage(), field.toString(), "df_" + field.getTag() + "." + subfield.getId());
    }

}
