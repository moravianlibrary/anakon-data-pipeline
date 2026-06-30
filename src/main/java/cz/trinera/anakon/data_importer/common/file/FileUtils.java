package cz.trinera.anakon.data_importer.common.file;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class FileUtils {

    private FileUtils() {}

    public static void deleteDirectory(Path directory) throws IOException, InterruptedException {
        int retries = 3;
        while (retries > 0) {
            try {
                org.apache.commons.io.FileUtils.deleteDirectory(directory.toFile());
                break;
            } catch (DirectoryNotEmptyException e) {
                retries--;
                Thread.sleep(100); // Wait for the lock/external process to release
                if (retries == 0) throw e;
            }
        }
    }

    public static void deleteIfEmpty(Path directory) throws IOException {
        try {
            Files.deleteIfExists(directory);
        } catch (DirectoryNotEmptyException ignored) {
        }
    }

    public static void deleteAllExcept(Path directory, Path... keep) throws IOException {
        Set<Path> resolved = Arrays.stream(keep)
                .filter(Objects::nonNull)
                .map(f -> directory.resolve(f).normalize())
                .collect(Collectors.toSet());
        deleteAllExcept(directory, resolved::contains);
    }

    public static void deleteAllExcept(Path directory, Predicate<Path> keep) throws IOException {
        try (Stream<Path> stream = Files.walk(directory)) {
            stream.sorted(Comparator.reverseOrder())
                    .filter(p -> !p.equals(directory))
                    .filter(p -> !keep.test(p.normalize()))
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            log.warn("Could not delete extracted file {}: {}", p, e.getMessage());
                        }
                    });
        }
    }
}
