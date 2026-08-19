package cz.trinera.anakon.data_importer.process.record.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum IssueType {

    INVALID_TAG("Field's tag cannot be empty."),
    INVALID_INDICATOR("Indicator contains invalid characters."),
    SUBFIELD_IS_EMPTY("Subfield code cannot be empty."),
    SUBFIELD_IS_TOO_LONG("Subfield code is too long."),
    SUBFIELD_HAS_INVALID_CHARACTERS("Subfield code has invalid characters.");

    private final String message;
}
