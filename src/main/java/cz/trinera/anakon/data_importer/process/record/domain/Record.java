package cz.trinera.anakon.data_importer.process.record.domain;

import com.fasterxml.jackson.annotation.*;
import com.google.common.hash.Hashing;
import cz.trinera.anakon.data_importer.process.record.domain.field.ControlField;
import cz.trinera.anakon.data_importer.process.record.domain.field.DataField;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record Record(
        String id,
        String leader,

        @JsonUnwrapped
        Metadata metadata,

        @JsonIgnore
        List<ControlField> controlFields,

        @JsonIgnore
        List<DataField> dataFields,

        @JsonProperty("errors")
        List<Issue> issues
) {

    @JsonAnyGetter
    public Map<String, Object> fieldMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        controlFields.forEach(cf -> map.put(cf.tag(), cf.value()));
        map.putAll(dataFields.stream().collect(Collectors.groupingBy(DataField::tag)));
        return map;
    }

    @JsonProperty("_data_hash")
    public String dataHash() {
        return Hashing.sha256()
                .hashString(id + leader + controlFields.toString() + dataFields.toString() + issues.toString(), StandardCharsets.UTF_8)
                .toString();
    }

}
