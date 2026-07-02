package cz.trinera.anakon.data_importer.download.archive;

import cz.trinera.anakon.data_importer.download.archive.unpacker.GzipUnpacker;
import cz.trinera.anakon.data_importer.download.archive.unpacker.TarUnpacker;
import cz.trinera.anakon.data_importer.download.archive.unpacker.ZipUnpacker;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Path;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ArchiveUnpackers {

    private final ArchiveDetector archiveDetector;

    private final ZipUnpacker zipUnpacker;
    private final TarUnpacker tarUnpacker;
    private final GzipUnpacker gzipUnpacker;

    public ArchiveUnpacker resolveUnpacker(Path archivePath) throws IOException {
        log.debug("Resolving unpacker for {}", archivePath);

        ArchiveFormat archiveFormat = archiveDetector.detectFormat(archivePath);

        return switch (archiveFormat) {
            case ZIP -> zipUnpacker;
            case TAR, TAR_GZ -> tarUnpacker;
            case GZIP -> gzipUnpacker;
        };
    }

}
