package cz.trinera.anakon.data_importer.process.record.mapper;

import com.google.inject.Provider;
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
    private final Provider<ProcessContext> contextProvider;

    public Field map(MarcField marcField) {
        Set<String> additionalControlFields = contextProvider.get().additionalControlField();
        if (marcField.isControl() || additionalControlFields.contains(marcField.toKey())) {
            return controlFieldMapper.map(marcField);
        } else {
            return dataFieldMapper.map(marcField);
        }
    }

}
