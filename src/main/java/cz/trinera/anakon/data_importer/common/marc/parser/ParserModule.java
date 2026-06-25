package cz.trinera.anakon.data_importer.common.marc.parser;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;

public class ParserModule extends AbstractModule {

    @Override
    protected void configure() {
        Multibinder<MarcParser> binder = Multibinder.newSetBinder(binder(), MarcParser.class);
        binder.addBinding().to(XmlMarcParser.class);
        binder.addBinding().to(BinaryMarcParser.class);
    }
}
