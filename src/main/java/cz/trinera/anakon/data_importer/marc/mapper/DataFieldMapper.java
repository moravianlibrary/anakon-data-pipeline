package cz.trinera.anakon.data_importer.marc.mapper;

import cz.trinera.anakon.data_importer.infra.elastic.ElasticDocument;
import cz.trinera.anakon.data_importer.marc.indexer.ErrorCode;
import cz.trinera.anakon.data_importer.marc.indexer.MarcValidator;
import org.xbib.marc.MarcField;

import java.util.*;

import static cz.trinera.anakon.data_importer.infra.elastic.ElasticDocument.*;
import static cz.trinera.anakon.data_importer.marc.indexer.ErrorCode.INVALID_INDICATOR;
import static cz.trinera.anakon.data_importer.marc.indexer.ErrorCode.INVALID_SUBFIELD;

public class DataFieldMapper {

    private final MarcValidator marcValidator = new MarcValidator();

    public void map(MarcField field, Builder builder) {
        String fieldId = "df_" + field.getTag();
        Map<String, DataEntry.Part> components = new HashMap<>();

        // 1. Indicators
        components.putAll(mapIndicators(fieldId, field, builder));

        // 2. Subfields
        components.putAll(mapSubfields(fieldId, field, builder));

        if (components.isEmpty()) {
            builder.reportIssue(fieldId, ErrorCode.MISSING_REQUIRED_FIELD, field);
        } else {
            builder.addData(fieldId, components);
        }
    }

    private Map<String, ElasticDocument.DataEntry.Part> mapIndicators(String fieldId, MarcField field, Builder builder) {
        String indicator = field.getIndicator();
        if (!field.isIndicatorValid()) {
            builder.reportIssue(fieldId, INVALID_INDICATOR, field);
            return Collections.emptyMap();
        }

        Map<String, ElasticDocument.DataEntry.Part> result = new LinkedHashMap<>();
        for (int i = 0; i < indicator.length(); i++) {
            char c = indicator.charAt(i);
            if (c == ' ') continue;

            result.put("ind_" + (i + 1), new DataEntry.Indicator("_" + c));
        }
        return result;
    }

    private Map<String, DataEntry.Part> mapSubfields(String fieldId, MarcField field, Builder builder) {
        Map<String, ElasticDocument.DataEntry.Part> result = new LinkedHashMap<>();

        for (MarcField.Subfield sub : field.getSubfields()) {
            if (marcValidator.isSubfieldIdValid(sub.getId())) {
                ((DataEntry.SubfieldGroup) result.computeIfAbsent(
                        sub.getId(),
                        _ -> new DataEntry.SubfieldGroup(new ArrayList<>())
                )).add(sub.getValue());
            } else {
                builder.reportIssue(fieldId + "." + sub.getId().replace(" ", "_blank"), INVALID_SUBFIELD, field);
            }
        }

        return result;
    }
}
