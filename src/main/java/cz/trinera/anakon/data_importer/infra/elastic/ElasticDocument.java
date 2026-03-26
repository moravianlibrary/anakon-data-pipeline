package cz.trinera.anakon.data_importer.infra.elastic;

import com.fasterxml.jackson.annotation.JsonValue;
import cz.trinera.anakon.data_importer.marc.indexer.ErrorCode;
import org.xbib.marc.MarcField;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ElasticDocument(String id, Map<String, FieldEntry> fields) {
    public sealed interface FieldEntry permits InfoEntry, ControlEntry, DataEntry, IssueEntry {}

    public record InfoEntry(@JsonValue String value) implements FieldEntry {}

    public record ControlEntry(@JsonValue String value) implements FieldEntry {}

    public record DataEntry(@JsonValue List<Map<String, Part>> components) implements FieldEntry {
        public sealed interface Part permits Indicator, SubfieldGroup {}

        public record Indicator(@JsonValue String value) implements Part {}

        public record SubfieldGroup(@JsonValue List<String> values) implements Part {
            public void add(String val) { this.values.add(val); }
        }

        public void add(Map<String, Part> component) { this.components.add(component); }
    }

    public record IssueEntry(@JsonValue List<ValidationIssue> issues) implements FieldEntry {}

    public record ValidationIssue(String fieldId, String code, String message, String value) {}

    public static class Builder {
        private final String id;
        private final Map<String, FieldEntry> fields = new LinkedHashMap<>();
        private final List<ElasticDocument.ValidationIssue> issues = new ArrayList<>();

        public Builder(String id) { this.id = id; }

        public Builder addField(String fieldId, FieldEntry entry) {
            fields.put(fieldId, entry);
            return this;
        }

        public Builder addInfo(String fieldId, String value) {
            return addField(fieldId, new InfoEntry(value));
        }

        public Builder addControl(String fieldId, String value) {
            return addField(fieldId, new ControlEntry(value));
        }

        public Builder addData(String fieldId, Map<String, DataEntry.Part> component) {
            ((DataEntry) fields.computeIfAbsent(fieldId, k -> new DataEntry(new ArrayList<>())))
                    .add(component);
            return this;
        }

        public Builder reportIssue(String fieldId, ErrorCode error, MarcField marcField) {
            issues.add(new ElasticDocument.ValidationIssue(fieldId, error.code(), error.description(), marcField.toString()));
            return this;
        }

        public ElasticDocument build() {
            if (!issues.isEmpty()) {
                fields.put("errors", new ElasticDocument.IssueEntry(List.copyOf(issues)));
            }
            return new ElasticDocument(id, Map.copyOf(fields));
        }
    }
}
