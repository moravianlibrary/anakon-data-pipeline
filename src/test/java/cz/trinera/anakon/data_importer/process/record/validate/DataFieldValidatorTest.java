package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import org.junit.jupiter.api.Test;
import org.xbib.marc.MarcField;

import static org.assertj.core.api.Assertions.assertThat;

class DataFieldValidatorTest {

    private final DataFieldValidator validator = new DataFieldValidator();

    @Test
    void validate_validField_noIssues() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("245").indicator("10").subfield("a", "Title").build(), issues);
        assertThat(issues.hasIssues()).isFalse();
    }

    @Test
    void validate_invalidTag_addsInvalidTagIssue() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("2-5").indicator("10").subfield("a", "Title").build(), issues);
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.INVALID_TAG.name()));
    }

    @Test
    void validate_invalidIndicator_addsInvalidIndicatorIssue() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("245").indicator("!!").subfield("a", "Title").build(), issues);
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.INVALID_INDICATOR.name()));
    }

    @Test
    void validate_blankSubfieldCode_addsSubfieldIsEmptyIssue() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("245").indicator("10").subfield(" ", "Title").build(), issues);
        assertThat(issues.getIssues()).anyMatch(i -> i.code().equals(IssueType.SUBFIELD_IS_EMPTY.name()));
    }

    @Test
    void validate_multipleIssues_allReported() {
        Issues issues = new Issues();
        validator.validate(MarcField.builder().tag("2-5").indicator("!!").subfield("a", "Title").build(), issues);
        assertThat(issues.getIssues()).hasSize(2);
    }
}
