package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import cz.trinera.anakon.data_importer.process.record.validate.Issues;
import org.xbib.marc.MarcField;

import java.util.Optional;
import java.util.stream.Collectors;

public class ControlFieldMapper {

    public Optional<ControlField> map(MarcField marcField, Issues issues) {
        if (!isTagValid(marcField.getTag())) {
            issues.addControlFieldIssue(IssueType.INVALID_TAG, marcField);
            return Optional.empty();
        }

        String value = marcField.isControl() ? marcField.getValue() : toControlField(marcField);

        return Optional.of(new ControlField("cf_" + marcField.getTag(), value));
    }

    private static String toControlField(MarcField field) {
        return field.getSubfields().stream()
                .map(sf -> sf.getId() + sf.getValue())
                .collect(Collectors.joining());
    }

    private boolean isTagValid(String tag) {
        return tag.matches("[A-Z0-9]{3}");
    }

}
