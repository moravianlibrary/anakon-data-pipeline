package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;
import cz.trinera.anakon.data_importer.process.record.domain.field.Subfield;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import org.apache.commons.lang3.CharUtils;
import org.xbib.marc.MarcField;

import java.util.List;
import java.util.Optional;

public class DataFieldMapper {

    public Optional<DataField> map(MarcField marcField, Issues issues) {
        if (!isTagValid(marcField)) {
            issues.addDataFieldIssue(IssueType.INVALID_TAG, marcField);
            return Optional.empty();
        }

        String tag = "df_" + marcField.getTag();
        Character ind1 = readIndicator(marcField, 0, issues);
        Character ind2 = readIndicator(marcField, 1, issues);
        validateIndicatorLength(marcField, issues);

        List<Subfield> subfields = marcField.getSubfields().stream()
                .flatMap(marcSubfield -> mapSubfield(marcField, marcSubfield, issues).stream()) //when empty skips
                .toList();

        return Optional.of(new DataField(tag, ind1, ind2, subfields));
    }

    private boolean isTagValid(MarcField marcField) {
        return marcField.isTagValid() && !marcField.getTag().isBlank();
    }

    private Character readIndicator(MarcField marcField, int index, Issues issues) {
        String indicator = marcField.getIndicator();
        if (indicator == null || index >= indicator.length()) {
            issues.addDataFieldIssue(IssueType.INVALID_INDICATOR, marcField);
            return null;
        }

        char c = indicator.charAt(index);
        if (Character.isSpaceChar(c)) {
            return null;
        }

        if (!Character.isLetterOrDigit(c)) {
            issues.addDataFieldIssue(IssueType.INVALID_INDICATOR, marcField);
            return null;
        }
        return c;
    }

    private void validateIndicatorLength(MarcField marcField, Issues issues) {
        String indicator = marcField.getIndicator();
        if (indicator != null && indicator.length() > 2) {
            issues.addDataFieldIssue(IssueType.INVALID_INDICATOR, marcField);
        }
    }

    private Optional<Subfield> mapSubfield(MarcField field, MarcField.Subfield marcSubfield, Issues issues) {
        String code = marcSubfield.getId();
        if (code == null || code.isBlank()) {
            issues.addDataSubFieldIssue(IssueType.SUBFIELD_IS_EMPTY, field, marcSubfield);
            return Optional.empty();
        }

        if (code.length() > 1) {
            issues.addDataSubFieldIssue(IssueType.SUBFIELD_IS_TOO_LONG, field, marcSubfield);
            return Optional.empty();
        }

        if (!CharUtils.isAsciiPrintable(code.charAt(0))) {
            issues.addDataSubFieldIssue(IssueType.SUBFIELD_HAS_INVALID_CHARACTERS, field, marcSubfield);
            return Optional.empty();
        }

        return Optional.of(new Subfield(code, marcSubfield.getValue()));
    }

}
