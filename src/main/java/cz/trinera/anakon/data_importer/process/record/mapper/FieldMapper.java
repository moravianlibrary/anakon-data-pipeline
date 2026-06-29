package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcField;

import java.util.Set;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class FieldMapper {

    private final ControlFieldMapper controlFieldMapper;
    private final DataFieldMapper dataFieldMapper;

    public Field map(MarcField marcField, ProcessContext context) {
        Set<String> additionalControlFields = context.additionalControlField();

        try {
            if (marcField.isControl() || additionalControlFields.contains(marcField.getTag())) {
                return controlFieldMapper.map(marcField);
            } else {
                return dataFieldMapper.map(marcField);
            }
        } catch (RuntimeException ex) {
            log.error("Failed to map field {}", marcField.getTag(), ex);
            return null;
        }
    }

}
