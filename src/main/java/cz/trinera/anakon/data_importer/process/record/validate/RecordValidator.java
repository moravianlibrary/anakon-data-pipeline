package cz.trinera.anakon.data_importer.process.record.validate;

import cz.trinera.anakon.data_importer.process.ProcessContext;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import org.xbib.marc.MarcField;
import org.xbib.marc.MarcRecord;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public class RecordValidator {

    private final FieldValidator fieldValidator;

    public Issues validate(MarcRecord marcRecord, ProcessContext context) {
        Issues issues = new Issues();

        for (MarcField field : marcRecord.getFields()) {
            fieldValidator.validate(field, context, issues);
        }

        return issues;
    }

}
