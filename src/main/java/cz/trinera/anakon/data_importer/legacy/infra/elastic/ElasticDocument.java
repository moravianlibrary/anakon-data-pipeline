package cz.trinera.anakon.data_importer.legacy.infra.elastic;

import co.elastic.clients.json.JsonData;
import com.fasterxml.jackson.annotation.JsonValue;
import cz.trinera.anakon.data_importer.legacy.Utils;
import cz.trinera.anakon.data_importer.legacy.marc.indexer.ErrorCode;
import org.xbib.marc.MarcField;

import java.util.*;

public record ElasticDocument(String id, Map<String, FieldEntry> fields) {

    public Map<String, JsonData> toJsonDataMap() {
        Map<String, JsonData> map = new HashMap<>();
        fields.forEach((k, v) -> map.put(k, JsonData.of(v)));
        return map;
    }

    public sealed interface FieldEntry permits InfoEntry, ControlEntry, DataEntry, IssueEntry {}

    public record InfoEntry(@JsonValue String value) implements FieldEntry {}

    public record ControlEntry(@JsonValue String value) implements FieldEntry {}

    public record DataEntry(@JsonValue List<Map<String, Part>> components) implements FieldEntry {
        public sealed interface Part permits Indicator, All, SubfieldGroup {}

        public record Indicator(@JsonValue String value) implements Part {}

        public record All(@JsonValue String value) implements Part {}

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
            issues.add(new ValidationIssue(fieldId, error.code(), error.description(), marcField.toString()));
            return this;
        }

        public ElasticDocument build() {
            fields.put("_data_hash", new InfoEntry(Utils.HashUtils.computeDataHash(fields)));
            if (!issues.isEmpty()) {
                fields.put("errors", new IssueEntry(List.copyOf(issues)));
            } else {
                fields.put("errors", new IssueEntry(new ArrayList<>()));
            }
            return new ElasticDocument(id, java.util.Map.copyOf(fields));
        }
    }
}
