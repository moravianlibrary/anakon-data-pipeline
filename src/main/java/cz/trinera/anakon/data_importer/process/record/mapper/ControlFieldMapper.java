package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import org.xbib.marc.MarcField;

import java.util.Optional;

public class ControlFieldMapper {

    public Optional<ControlField> map(MarcField marcField, Issues issues) {
        if (!isTagValid(marcField.getTag())) {
            issues.addControlFieldIssue(IssueType.INVALID_TAG, marcField);
            return Optional.empty();
        }
        return Optional.of(new ControlField("cf_" + marcField.getTag(), marcField.getValue()));
    }

    private boolean isTagValid(String tag) {
        return tag.matches("[A-Z0-9]{3}");
    }

}
