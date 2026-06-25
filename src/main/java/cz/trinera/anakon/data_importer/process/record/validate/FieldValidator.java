package cz.trinera.anakon.data_importer.process.record.validate;

import com.google.inject.Inject;
import cz.trinera.anakon.data_importer.process.ProcessContext;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.MarcField;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public class FieldValidator {

    private final ControlFieldValidator controlFieldValidator;
    private final DataFieldValidator dataFieldValidator;

    public void validate(MarcField field, ProcessContext context, Issues issues) {
        if (isControlField(field, context)) {
            controlFieldValidator.validate(field, issues);
        } else {
            dataFieldValidator.validate(field, issues);
        }
    }

    private static boolean isControlField(MarcField field, ProcessContext context) {
        return field.isControl() && !context.additionalControlFields().contains(field.getTag());
    }

}
