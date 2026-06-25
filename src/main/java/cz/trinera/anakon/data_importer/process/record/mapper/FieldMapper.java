package cz.trinera.anakon.data_importer.process.record.mapper;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.MarcField;

import java.util.Set;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class FieldMapper {

    private final ControlFieldMapper controlFieldMapper;
    private final DataFieldMapper dataFieldMapper;

    public Field map(MarcField marcField, ProcessContext context) {
        Set<String> additionalControlFields = context.additionalControlField();
        if (marcField.isControl() || additionalControlFields.contains(marcField.toKey())) {
            return controlFieldMapper.map(marcField);
        } else {
            return dataFieldMapper.map(marcField);
        }
    }

}
