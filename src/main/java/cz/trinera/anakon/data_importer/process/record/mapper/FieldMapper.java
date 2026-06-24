package cz.trinera.anakon.data_importer.process.record.mapper;

import com.google.inject.Inject;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import cz.trinera.anakon.data_importer.process.record.domain.field.Field;
import org.xbib.marc.MarcField;

public class FieldMapper {

    private final ControlFieldMapper controlFieldMapper;
    private final DataFieldMapper dataFieldMapper;

    private final ProcessContext context;

    @Inject
    public FieldMapper(ControlFieldMapper controlFieldMapper, DataFieldMapper dataFieldMapper, ProcessContext context) {
        this.controlFieldMapper = controlFieldMapper;
        this.dataFieldMapper = dataFieldMapper;
        this.context = context;
    }

    public Field map(MarcField marcField) {
        if (marcField.isControl() || context.getAdditionalControlFields().contains(marcField.toKey())) {
            return controlFieldMapper.map(marcField);
        } else {
            return dataFieldMapper.map(marcField);
        }
    }

}
