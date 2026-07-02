package cz.trinera.anakon.data_importer.common.inject;

import com.google.inject.ConfigurationException;
import com.google.inject.Injector;
import lombok.RequiredArgsConstructor;
import picocli.CommandLine;

/**
 * Teaches our CLI how to inject classes when annotated with @Inject
 */
@RequiredArgsConstructor
public class GuiceCliFactory implements CommandLine.IFactory {

    private final Injector injector;

    @Override
    public <K> K create(Class<K> aClass) throws Exception {
        try {
            return injector.getInstance(aClass);
        } catch (ConfigurationException e) {
            return CommandLine.defaultFactory().create(aClass);
        }
    }
}
