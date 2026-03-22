package cz.trinera.anakon.data_importer.marc.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.infra.elastic.ElasticDocument;
import org.xbib.marc.Marc;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

public class Utils {

    public static MarcRecord readRecordFromFile(String fileName) throws IOException {
        InputStream recordJson = MarcElasticMapperTest.class.getResourceAsStream(fileName);
        LinkedHashMap<String, Object> recordMap = new ObjectMapper().readValue(recordJson, new TypeReference<>() {});
        return Utils.mapRecord(recordMap);
    }

    public static ElasticDocument readElasticDocumentFromFile(String fileName) throws IOException {
        InputStream recordJson = MarcElasticMapperTest.class.getResourceAsStream(fileName);
        return new ObjectMapper().readValue(recordJson, ElasticDocument.class);
    }

    @SuppressWarnings("unchecked")
    public static MarcRecord mapRecord(Map<String, Object> recordMap) {
        Marc.Builder recordBuilder = Marc.builder();

        for (Map.Entry<String, Object> entry : recordMap.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            if (value == null) {
                continue;
            }

            switch (key) {
                case "_FORMAT":
                    recordBuilder.setFormat(value.toString());
                    continue;
                case "_TYPE":
                    recordBuilder.setType(value.toString());
                    continue;
                case "_LEADER":
                    recordBuilder.leader(value.toString());
                    continue;
            }

            String tag = key;

            if (value instanceof Map) {
                Map<String, Object> occurrences = (Map<String, Object>) value;

                for (Object occurrenceVal : occurrences.values()) {
                    MarcField.Builder fieldBuilder = MarcField.builder().tag(tag);

                    if (occurrenceVal instanceof String) {
                        fieldBuilder.value((String) occurrenceVal);

                    } else if (occurrenceVal instanceof Map) {
                        Map<String, Object> indicatorsMap = (Map<String, Object>) occurrenceVal;

                        for (Map.Entry<String, Object> indEntry : indicatorsMap.entrySet()) {
                            String indicatorStr = indEntry.getKey();
                            fieldBuilder.indicator(indicatorStr);

                            Object subfieldsObj = indEntry.getValue();
                            if (subfieldsObj instanceof Map) {
                                Map<String, Object> subfieldsMap = (Map<String, Object>) subfieldsObj;

                                // Add all subfields
                                for (Map.Entry<String, Object> subEntry : subfieldsMap.entrySet()) {
                                    String subfieldCode = subEntry.getKey();
                                    String subfieldValue = String.valueOf(subEntry.getValue());
                                    fieldBuilder.subfield(subfieldCode, subfieldValue);
                                }
                            }
                        }
                    }

                    // Build and add the field to the record
                    recordBuilder.addField(fieldBuilder.build());
                }
            }
        }

        return recordBuilder.buildRecord();
    }

}
