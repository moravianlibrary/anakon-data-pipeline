package cz.trinera.anakon.data_importer.legacy.marc.indexer;

import org.slf4j.helpers.MessageFormatter;

public enum ErrorCode {

    NULL_VALUE("Value cannot be null"),
    MISSING_REQUIRED_FIELD("Missing required field"),
    INVALID_SUBFIELD( "Subfield contains invalid characters"),
    INVALID_INDICATOR( "Indicator contains invalid characters"),
    SUBFIELD_MISMATCH("Subfield structure is malformed");

    private final String code;
    private final String description;

    ErrorCode(String description) {
        this.code = name();
        this.description = description;
    }

    public String code() { return code; }
    public String description(Object... args) {
        return MessageFormatter.arrayFormat(description, args).getMessage();
    }
}
