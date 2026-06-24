package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.record.domain.Issue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Issues {

    private final List<Issue> issues = new ArrayList<>();

    public void addIssue(Issue issue) {
        this.issues.add(issue);
    }

    public boolean hasIssues() {
        return !issues.isEmpty();
    }
    public List<Issue> getIssues() {
        return Collections.unmodifiableList(issues);
    }

}
