package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.record.domain.Record;

public record MappingResult(Record record, int failedFields) {}
