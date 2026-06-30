package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.record.domain.Issue;
import cz.trinera.anakon.data_importer.process.record.domain.IssueType;
import org.xbib.marc.MarcField;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Issues {

    private final List<Issue> issues = new ArrayList<>();

    public void addIssue(Issue issue) {
        this.issues.add(issue);
    }

    public void addControlFieldIssue(IssueType type, MarcField field) {
        addIssue(Issue.fromControlField(type, field));
    }

    public void addDataFieldIssue(IssueType type, MarcField field) {
        addIssue(Issue.fromDataField(type, field));
    }

    public void addDataSubFieldIssue(IssueType type, MarcField field, MarcField.Subfield subfield) {
        addIssue(Issue.fromDataField(type, field, subfield));
    }

    public boolean hasIssues() {
        return !issues.isEmpty();
    }

    public List<Issue> getIssues() {
        return Collections.unmodifiableList(issues);
    }

}
