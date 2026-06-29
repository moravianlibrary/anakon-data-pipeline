package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import static org.assertj.core.api.Assertions.assertThat;

class ControlFieldValidatorTest {

    private final ControlFieldValidator validator = new ControlFieldValidator();

    @Test
    void validate_validTag_noIssues() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("001").value("abc").build(), issues);
        assertThat(issues.hasIssues()).isFalse();
    }

    @Test
    void validate_lowercaseTag_addsInvalidTagIssue() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("00a").value("abc").build(), issues);
        assertThat(issues.getIssues()).hasSize(1);
        assertThat(issues.getIssues().get(0).code()).isEqualTo(IssueType.INVALID_TAG.name());
    }

    @Test
    void validate_tagWithSpecialCharacters_addsInvalidTagIssue() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("0-1").value("abc").build(), issues);
        assertThat(issues.getIssues()).hasSize(1);
        assertThat(issues.getIssues().get(0).code()).isEqualTo(IssueType.INVALID_TAG.name());
    }
}
