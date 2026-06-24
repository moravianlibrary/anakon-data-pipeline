package cz.trinera.anakon.data_importer.process.record.domain.field;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonKey;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record DataField(
        @JsonKey String tag,
        char ind1,
        char ind2,
        @JsonIgnore List<Subfield> subfields
) implements Field {

    @JsonAnyGetter
    public Map<Character, List<Subfield>> subfieldMap() {
        if (subfields == null) return Collections.emptyMap();
        return subfields.stream().collect(Collectors.groupingBy(Subfield::code));
    }

    @JsonProperty("_all")
    public String allSubfields() {
        return subfields.stream().map(Subfield::value).collect(Collectors.joining());
    }

}
