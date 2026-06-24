package cz.trinera.anakon.data_importer.process.record.domain;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record Record(
        String id,
        String leader,
        @JsonUnwrapped Metadata metadata,
        @JsonIgnore List<Field> fields,
        @JsonProperty("errors") List<Issue> issues
) {

    @JsonAnyGetter
    public Map<String, List<Field>> fieldMap() {
        if (fields == null) return Collections.emptyMap();
        return fields.stream().collect(Collectors.groupingBy(Field::tag));
    }

}
