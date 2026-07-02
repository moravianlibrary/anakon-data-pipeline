package cz.trinera.anakon.data_importer.process.record.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Metadata(
        String library,
        String base,

        @JsonProperty("_import_source")
        String sourceFile,

        @JsonProperty("_import_timestamp")
        String importedAt
) {

}
