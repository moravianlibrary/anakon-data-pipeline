package cz.trinera.anakon.data_importer.process;

import com.google.inject.Singleton;
import lombok.Data;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

@Data
@Singleton
public class ProcessContext {

    private String library;
    private String base;
    private Path sourceFile;
    private Path outputDirectory;
    private Set<String> additionalControlFields;

    public void initialize(String library, String base, Path sourceFile, Path outputDirectory, Set<String> additionalControlField) {
        this.library = library;
        this.base = base;
        this.sourceFile = sourceFile;
        this.outputDirectory = outputDirectory;
        this.additionalControlFields = additionalControlField == null ? new HashSet<>() : additionalControlField;
    }

}
