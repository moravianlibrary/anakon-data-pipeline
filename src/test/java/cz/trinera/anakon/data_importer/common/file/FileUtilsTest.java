package cz.trinera.anakon.data_importer.common.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileUtilsTest {

    @TempDir
    Path unpackDirectory;

    /**
     * Simulates the structure after unpacking: a subdirectory with the target file and some extra files.
     *
     *   unpackDirectory/
     *     subdir/
     *       export.mrc      ← this is pathToFile, must be kept
     *       unwanted.txt    ← must be deleted
     *     other.txt         ← must be deleted
     */
    @Test
    void deleteAllExcept_relativePathPredicate_deletesEverythingIncludingTarget() throws IOException {
        Path targetFile = createStructure();
        Path pathToFile = Path.of("subdir/export.mrc"); // relative, as supplied via -f flag

        // BUG: relative path never equals the absolute path yielded by Files.walk
        FileUtils.deleteAllExcept(unpackDirectory, p -> p.equals(pathToFile.normalize()));

        assertThat(targetFile).doesNotExist(); // target was wrongly deleted
    }

    @Test
    void deleteAllExcept_resolvedAbsolutePathPredicate_keepsOnlyTargetFile() throws IOException {
        Path targetFile = createStructure();
        Path pathToFile = Path.of("subdir/export.mrc");

        // FIX: resolve against unpackDirectory so the predicate sees an absolute path
        FileUtils.deleteAllExcept(unpackDirectory, p -> p.equals(unpackDirectory.resolve(pathToFile).normalize()));

        assertThat(targetFile).exists();
        assertThat(unpackDirectory.resolve("subdir/unwanted.txt")).doesNotExist();
        assertThat(unpackDirectory.resolve("other.txt")).doesNotExist();
    }

    private Path createStructure() throws IOException {
        Path subdir = Files.createDirectory(unpackDirectory.resolve("subdir"));
        Path targetFile = Files.createFile(subdir.resolve("export.mrc"));
        Files.createFile(subdir.resolve("unwanted.txt"));
        Files.createFile(unpackDirectory.resolve("other.txt"));
        return targetFile;
    }
}
