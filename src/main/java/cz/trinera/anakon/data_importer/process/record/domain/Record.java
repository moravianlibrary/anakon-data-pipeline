package cz.trinera.anakon.data_importer.process.record.domain;

import com.fasterxml.jackson.annotation.*;
import com.google.common.hash.Hashing;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record Record(
        String id,
        String leader,

        @JsonUnwrapped
        Metadata metadata,

        @JsonIgnore
        List<Field> fields,

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        @JsonProperty("errors")
        List<Issue> issues
) {

    @JsonAnyGetter
    public Map<String, List<Field>> fieldMap() {
        if (fields == null) return Collections.emptyMap();
        return fields.stream().collect(Collectors.groupingBy(Field::tag));
    }

    @JsonProperty("_data_hash")
    public String dataHash() {
        return Hashing.sha256()
                .hashString(id + leader + fields.toString(), StandardCharsets.UTF_8)
                .toString();
    }

}
