package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.record.domain.Issue;
import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import org.apache.commons.lang3.CharUtils;
import org.xbib.marc.MarcField;

public class DataFieldValidator {

    void validate(MarcField field, Issues issues) {
        validateTag(field, issues);
        validateIndicator(field, issues);
        for (MarcField.Subfield subfield : field.getSubfields()) {
            validateSubfield(field, subfield, issues);
        }
    }

    private void validateTag(MarcField field, Issues issues) {
        if (!field.isTagValid() || field.getTag().isBlank()) {
            issues.addIssue(Issue.fromDataField(IssueType.INVALID_TAG, field));
        }
    }

    private void validateIndicator(MarcField field, Issues issues) {
        if (!field.isIndicatorValid()) {
            issues.addIssue(Issue.fromDataField(IssueType.INVALID_INDICATOR, field));
        }
    }

    private void validateSubfield(MarcField field, MarcField.Subfield subfield, Issues issues) {
        String code = subfield.getId();
        if (code.length() != 1 ) {
            issues.addIssue(Issue.fromDataField(IssueType.SUBFIELD_IS_TOO_LONG, field, subfield));
        }
        if (code.isBlank()) {
            issues.addIssue(Issue.fromDataField(IssueType.SUBFIELD_IS_EMPTY, field, subfield));
        }
        if (!CharUtils.isAsciiPrintable(code.charAt(0))) {
            issues.addIssue(Issue.fromDataField(IssueType.SUBFIELD_HAS_INVALID_CHARACTERS, field, subfield));
        }
    }

}
