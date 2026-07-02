package cz.trinera.anakon.data_importer.process;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;

public record ProcessContext(
        String library,
        String base,
        Path sourcePath,
        Path sourceFile, // same as sourcePath if file, file in that directory otherwise
        Path outputDirectory,
        Set<String> additionalControlField
) {

    public Set<String> additionalControlFields() {
        if (additionalControlField == null) return Collections.emptySet();
        return additionalControlField;
    }

    public ProcessContext withSourceFile(Path sourceFile) {
        return new ProcessContext(library, base, sourcePath, sourceFile, outputDirectory, additionalControlField);
    }

}
