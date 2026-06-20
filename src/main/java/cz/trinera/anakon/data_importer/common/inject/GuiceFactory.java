package cz.trinera.anakon.data_importer.common.inject;

import com.google.inject.Injector;
import lombok.RequiredArgsConstructor;
import picocli.CommandLine;

@RequiredArgsConstructor
public class GuiceFactory implements CommandLine.IFactory {

    private final Injector injector;

    @Override
    public <K> K create(Class<K> aClass) throws Exception {
        return injector.getInstance(aClass);
    }
}
