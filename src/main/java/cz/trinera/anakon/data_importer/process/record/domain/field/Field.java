package cz.trinera.anakon.data_importer.process.record.domain.field;

public sealed interface Field permits ControlField, DataField {

    String tag();

}
