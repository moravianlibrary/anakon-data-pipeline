package cz.trinera.anakon.data_importer.common.file;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

public class FileSort {

    private FileSort() {}

    public static File[] byNumericPrefix(Path directory) {
        File[] files = Objects.requireNonNull(directory.toFile().listFiles((d, n) -> true));
        Arrays.sort(files, Comparator.comparing(f -> {
            String digits = f.getName().replaceAll("[^0-9]", "");
            return digits.isEmpty() ? BigInteger.ZERO : new BigInteger(digits);
        }));
        return files;
    }
}
