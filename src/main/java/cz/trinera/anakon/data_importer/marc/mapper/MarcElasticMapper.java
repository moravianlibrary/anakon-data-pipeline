package cz.trinera.anakon.data_importer.marc.mapper;

import cz.trinera.anakon.data_importer.Utils;
import cz.trinera.anakon.data_importer.infra.elastic.ElasticDocument;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class MarcElasticMapper {

    private final String library;
    private final String base;

    private final Set<String> additionalControlFields;

    private final MarcElasticAutoFixer autoFixer;

    public MarcElasticMapper(String library, String base, Set<String> additionalControlFields, MarcElasticAutoFixer autoFixer) {
        this.library = library;
        this.base = base;
        this.additionalControlFields = additionalControlFields;
        this.autoFixer = autoFixer;
    }

    public ElasticDocument toDocument(MarcRecord record, String source) {
        String recordId = Utils.extractRecordId(record);

        Map<String, String> controlFields = new LinkedHashMap<>();
        Map<String, List<Map<String, String>>> dataFields = new LinkedHashMap<>();
        Map<String, List<Map<String, String>>> errorFields = new LinkedHashMap<>();

        for (MarcField field : record.getFields()) {
            if (isControlField(field)) {
                mapControlField(field, controlFields);
            } else {
                mapDataField(field, dataFields, errorFields);
            }
        }

        Map<String, Object> document = buildRootDocument(record, recordId, source);
        document.putAll(controlFields);
        document.putAll(dataFields);
        if (!errorFields.isEmpty())
            document.put("e", errorFields);

        return new ElasticDocument((String) document.get("id"), document);
    }

    private boolean isControlField(MarcField field) {
        return field.isControl() || additionalControlFields.contains(field.getTag());
    }

    // -----------------------
    // Control field mapping
    // -----------------------

    private void mapControlField(MarcField field, Map<String, String> controlFields) {
        String key = "cf_" + field.getTag();
        String value = field.getValue();

        if (value == null || value.isEmpty()) {
            value = field.getSubfields().stream()
                    .map(sf -> sf.getId() + sf.getValue())
                    .collect(Collectors.joining());
        }

        if (controlFields.containsKey(key)) {
            key += "_dup" + countWithPrefix(controlFields.keySet(), key);
        }

        controlFields.put(key, value);
    }

    // -----------------------
    // Data field mapping
    // -----------------------

    private void mapDataField(MarcField field, Map<String, List<Map<String, String>>> dataFields, Map<String, List<Map<String, String>>> errorFields) {
        String dfKey = "df_" + field.getTag();

        boolean fixed = autoFixer.tryFix(field, dataFields);
        if (fixed) {
            log.warn("Auto-fixed invalid field '{}': {}", field.getTag(), field);
        }

        if (!field.isValid() && !fixed) {
            log.warn("Could not map invalid field '{}': {}", field.getTag(), field);
            Map<String, String> errors = field.getSubfields().stream()
                    .collect(Collectors.toMap(
                            MarcField.Subfield::getId,
                            MarcField.Subfield::getValue,
                            (v1, _) -> v1 // handle duplicate keys if any
                    ));
            errorFields.computeIfAbsent(dfKey, _ -> new ArrayList<>()).add(errors);
            return;
        }

        Map<String, String> out = new LinkedHashMap<>();

        // Indicators
        String indicator = field.getIndicator();
        if (indicator != null) {
            char[] indicators = indicator.toCharArray();
            for (int i = 0; i < indicators.length; i++) {
                if (indicators[i] != ' ') {
                    out.put("ind_" + (i + 1), "_" + indicators[i]);
                }
            }
        }

        // Subfields
        for (MarcField.Subfield subfield : field.getSubfields()) {
            String subfieldId = subfield.getId();

            if (subfieldId == null || subfieldId.trim().isBlank()) {
                subfieldId = "_blank";
                errorFields.computeIfAbsent(dfKey, _ -> new ArrayList<>()).add(Map.of(subfieldId, subfield.getValue()));
                continue;
            }

            if (subfieldId.contains(" ")) {
                subfieldId = subfieldId.replaceAll(" ", "_");
                errorFields.computeIfAbsent(dfKey, _ -> new ArrayList<>()).add(Map.of(subfieldId, subfield.getValue()));
                continue;
            }

            // check if duplicate
            if (out.containsKey(subfieldId)) {
                log.info("Duplicate subfield id '{}': {}", subfieldId, field);
                subfieldId += "_dup";
                errorFields.computeIfAbsent(dfKey, _ -> new ArrayList<>()).add(Map.of(subfieldId, subfield.getValue()));
                continue;
            }

            out.put(subfieldId, subfield.getValue());
        }

        if (!out.isEmpty()) {
            dataFields.computeIfAbsent(dfKey, _ -> new ArrayList<>())
                    .add(out);
        }
    }

    private Map<String, Object> buildRootDocument(MarcRecord record, String recordId, String source) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("library", library);
        document.put("base", base);
        document.put("_import_source", source);
        document.put("_import_timestamp", Instant.now().toString());
        document.put("id", Utils.makeId(library, base, recordId));
        document.put("leader", record.getRecordLabel().toString());
        return document;
    }

    private long countWithPrefix(Collection<String> items, String prefix) {
        return items.stream()
                .filter(item -> item.startsWith(prefix))
                .count();
    }

    // ///////////

    /*
    public ElasticDocument toDocument(MarcRecord marcRecord, String sourceFile) {
        Map<String, Object> controlFields = new LinkedHashMap<>();
        Map<String, List<Object>> dataFields = new LinkedHashMap<>();
        Map<String, List<String>> errorFields = new LinkedHashMap<>();

        for (MarcField marcField: marcRecord.getFields()) {
            if (!marcField.isValid()) {
                handleInvalidField(marcField, dataFields, errorFields);
            } else {
                handleValidField(marcField, controlFields, dataFields);
            }
        }

        String elasticId = Utils.makeId(library, base, extractRecordId(marcRecord));
        Map<String, Object> document = buildRootDocument(marcRecord, library, base, sourceFile);
        document.putAll(controlFields);
        document.putAll(dataFields);
        document.putAll(errorFields);
        return new ElasticDocument(elasticId, document);
    }

    private void handleValidField(MarcField marcField,
                                         Map<String, Object> controlFields,
                                         Map<String, List<Object>> dataFields) {
        if (isControlField(marcField)) {
            String value = marcField.getValue();

            // handle additional control fields
            if (value == null || value.isEmpty()) {
                value = marcField.getSubfields().stream()
                        .map(f -> f.getId() + f.getValue())
                        .collect(Collectors.joining(""));
            }

            controlFields.put("cf_" + marcField.getTag(), value);
        } else {
            dataFields.computeIfAbsent("df_" + marcField.getTag(), _ -> new ArrayList<>())
                    .add(mapDataField(marcField));
        }
    }

    private void handleInvalidField(MarcField marcField,
                                    Map<String, List<Object>> dataFields,
                                    Map<String, List<String>> errorFields) {
        boolean fixed = false;

        if (!isControlField(marcField)) {
            Map<String, Object> fixedField = autoFixer.tryFixDataField(marcField);
            if (fixedField != null && !fixedField.isEmpty()) {
                dataFields.computeIfAbsent("df_" + marcField.getTag(), _ -> new ArrayList<>())
                        .add(fixedField);
                log.warn("Auto-fixed data field '{}' with {}", fixedField, fixedField);
                fixed = true;
            }
        }

        if (!fixed) {
            String errKey = (isControlField(marcField) ? "err.cf_" : "err.df_") + marcField.getTag();
            errorFields.computeIfAbsent(errKey, _ -> new ArrayList<>()).add(marcField.toString());
        }
    }

    private static Map<String, Object> mapDataField(MarcField marcField) {
        Map<String, Object> fieldMap = new LinkedHashMap<>();

        // map indicators
        String ind = marcField.getIndicator();
        if (ind != null) {
            char[] indicators = ind.toCharArray();
            for (int i = 0; i < indicators.length; i++) {
                if (indicators[i] != ' ') {
                    fieldMap.put("ind_" + (i + 1), "_" + indicators[i]);
                }
            }
        }

        // map subfields
        for (MarcField.Subfield subfield : marcField.getSubfields()) {
            if (!subfield.getId().trim().isEmpty()) {
                fieldMap.put(subfield.getId(), subfield.getValue());
            }
        }
        return fieldMap;
    }



    private boolean isControlField(MarcField marcField) {
        return marcField.isControl() || additionalControlFields.contains(marcField.getTag());
    }

    private static Map<String, Object> buildRootDocument(MarcRecord record, String library, String base, String source) {
        Map<String, Object> document = new LinkedHashMap<>();
        String id = extractRecordId(record);

        document.put("library", library);
        document.put("base", base);
        document.put("_import_source", source);
        document.put("_import_timestamp", Instant.now().toString());
        document.put("id", Utils.makeId(library, base, id));
        document.put("leader", record.getRecordLabel().toString());

        return document;
    }

    private static String extractRecordId(MarcRecord record) {
        if (record.getFields("001").isEmpty()) {
            return String.valueOf(record.hashCode());
        } else {
            return record.getFields("001").getLast().getValue();
        }
    }
     */

    // /////////////////////////

    /*
    private static final List<String> EXTRA_CONTROL_FIELDS = List.of("FMT");

    public ElasticDocument toDocument(MarcRecord record, String source) {
        Map<String, Object> document = new LinkedHashMap<>();

        Map<String, Object> controlFields = new LinkedHashMap<>();
        Map<String, List<Object>> dataFields = new LinkedHashMap<>();
        Map<String, String> invalidFields = new LinkedHashMap<>();

        String id;
        if (record.getFields("001").isEmpty()) {
            id = String.valueOf(record.hashCode());
        } else {
            id = record.getFields("001").getLast().getValue();
        }


        for (MarcField marcField : record.getFields()) {
            if (marcField.isControl()) {
                controlFields.put("cf_" + marcField.getTag(), marcField.getValue());
            } else if (EXTRA_CONTROL_FIELDS.contains(marcField.getTag())) {
                String value = marcField.getSubfields().stream().map(f -> f.getId() + f.getValue()).collect(Collectors.joining(""));
                controlFields.put("cf_" + marcField.getTag(), value);
            } else {
                dataFields.computeIfAbsent("df_" + marcField.getTag(), _ -> new ArrayList<>())
                        .add(mapDataField(marcField, id, invalidFields));
            }
        }

        document.put("library", library);
        document.put("base", base);
        document.put("_import_source", source);
        document.put("_import_timestamp", Instant.now().toString());
        document.put("id", Utils.makeId(library, base, id));
        document.put("leader", record.getRecordLabel().toString());

        if (!invalidFields.isEmpty()) {
            var a = new ArrayList<>();
            a.add(invalidFields);
            dataFields.put("err", a);
        }

        document.putAll(controlFields);

        List<String> delete = new ArrayList<>();
        for (var field : dataFields.entrySet()) {
            field.getValue().removeIf(Objects::isNull);
            if (field.getValue().isEmpty()) {
                delete.add(field.getKey());
            }
        }

        delete.forEach(dataFields::remove);

        document.putAll(dataFields);

        return new ElasticDocument(document.get("id").toString(), document);
    }

    private static Map<String, Object> mapDataField(MarcField marcField, String id, Map<String, String> invalidFields) {
        Map<String, Object> fieldMap = new LinkedHashMap<>();

        if (!marcField.isValid()) {
            invalidFields.put("df_" + marcField.getTag(), marcField.getSubfields().stream().map(f -> f.getId() + ':' + f.getValue()).collect(Collectors.joining("-")));
            return null;
        }

        // map indicators
        char[] indicators = marcField.getIndicator().toCharArray();
        for (int i = 0; i < indicators.length; i++) {
            if (indicators[i] != ' ') {
                fieldMap.put("ind_" + (i + 1), "_" + indicators[i]);
            }
        }

        // map subfields
        for (MarcField.Subfield subfield : marcField.getSubfields()) {
            if (!subfield.getId().trim().isEmpty()) {
                fieldMap.put(subfield.getId(), subfield.getValue());
            }
        }
        return fieldMap;
    }

    private static Map<String, Object> mapInvalidDataField(MarcField marcField, Map<String, Object> fieldMap, String id) {
        log.warn("Unable to parse data field '{}' with value: '{}'",  marcField.getTag(), marcField.getFirstSubfield().getValue());
        fieldMap.put("!", marcField.getSubfields().stream().map(f -> f.getId() + ":" + f.getValue()).collect(Collectors.joining("-")));
        return fieldMap;
    }
    */
}
