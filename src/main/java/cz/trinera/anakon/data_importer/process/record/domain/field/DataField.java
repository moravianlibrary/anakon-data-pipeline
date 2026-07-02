package cz.trinera.anakon.data_importer.process.record.domain.field;

import com.fasterxml.jackson.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record DataField(
        @JsonKey
        String tag,

        @JsonProperty("ind_1")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        Character ind1,

        @JsonProperty("ind_2")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        Character ind2,

        @JsonIgnore
        List<Subfield> subfields
) implements Field {

    @JsonAnyGetter
    public Map<String, List<Subfield>> subfieldMap() {
        if (subfields == null) return Collections.emptyMap();
        return subfields.stream().collect(Collectors.groupingBy(Subfield::code));
    }

    @JsonProperty("_all")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String allSubfields() {
        if (subfields == null || subfields.isEmpty()) return null;
        String result = subfields.stream().map(Subfield::value).collect(Collectors.joining(" "));
        return result.isEmpty() ? null : result;
    }

}
