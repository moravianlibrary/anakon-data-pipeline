package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.record.domain.Issue;
import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import org.xbib.marc.MarcField;

public class ControlFieldValidator {

    public void validate(MarcField field, Issues issues) {
        validateTag(field, issues);
    }

    private void validateTag(MarcField field, Issues issues) {
        String tag = field.getTag();
        if (!tag.matches("[A-Z0-9]{3}")) {
            issues.addIssue(Issue.fromControlField(IssueType.INVALID_TAG, field));
        }
    }

}
