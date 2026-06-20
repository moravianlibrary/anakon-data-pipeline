package cz.trinera.anakon.data_importer.split;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import cz.trinera.anakon.data_importer.split.splitter.BinaryMarcSplitter;
import cz.trinera.anakon.data_importer.split.splitter.MarcSplitter;
import cz.trinera.anakon.data_importer.split.splitter.XmlMarcSplitter;

public class SplitModule extends AbstractModule {

    @Override
    protected void configure() {
        Multibinder<MarcSplitter> binder = Multibinder.newSetBinder(binder(), MarcSplitter.class);
        binder.addBinding().to(XmlMarcSplitter.class);
        binder.addBinding().to(BinaryMarcSplitter.class);
    }

}
