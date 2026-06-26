package cz.trinera.anakon.data_importer.process.record.domain.field;

import com.fasterxml.jackson.annotation.JsonKey;
import com.fasterxml.jackson.annotation.JsonValue;

public record Subfield(
        @JsonKey
        String code,

        @JsonValue
        String value
) {}
