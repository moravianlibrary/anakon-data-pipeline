package cz.trinera.anakon.data_importer.legacy.marc.mapper;

import cz.trinera.anakon.data_importer.legacy.infra.elastic.ElasticDocument;
import cz.trinera.anakon.data_importer.legacy.marc.indexer.ErrorCode;
import org.xbib.marc.MarcField;

import java.util.Set;
import java.util.stream.Collectors;


public class ControlFieldMapper {

    private final Set<String> additionalControlFields;

    public ControlFieldMapper(Set<String> additionalControlFields) {
        this.additionalControlFields = additionalControlFields;
    }

    public void map(MarcField field, ElasticDocument.Builder builder) {
        String fieldId = "cf_" + field.getTag();
        String value = mapValue(field);

        if (value == null) {
            builder.reportIssue(fieldId, ErrorCode.NULL_VALUE, field);
        } else {
            builder.addControl(fieldId, value);
        }
    }

    private String mapValue(MarcField field) {
        String value = field.getValue();
        if (value == null && additionalControlFields.contains(field.getTag())) {
            value = toControlField(field);
        }
        return value;
    }

    private static String toControlField(MarcField field) {
        return field.getSubfields().stream()
                .map(sf -> sf.getId() + sf.getValue())
                .collect(Collectors.joining());
    }

}
