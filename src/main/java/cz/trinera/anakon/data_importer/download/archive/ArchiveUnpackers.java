package cz.trinera.anakon.data_importer.download.archive;

import cz.trinera.anakon.data_importer.download.archive.unpacker.GzipUnpacker;
import cz.trinera.anakon.data_importer.download.archive.unpacker.TarUnpacker;
import cz.trinera.anakon.data_importer.download.archive.unpacker.ZipUnpacker;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

import java.nio.file.Path;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ArchiveUnpackers {

    private final ArchiveDetector archiveDetector;

    private final ZipUnpacker zipUnpacker;
    private final TarUnpacker tarUnpacker;
    private final GzipUnpacker gzipUnpacker;

    public ArchiveUnpacker resolveUnpacker(Path archivePath) throws Exception {
        ArchiveFormat archiveFormat = archiveDetector.detectFormat(archivePath);

        return switch (archiveFormat) {
            case ZIP -> zipUnpacker;
            case TAR, TAR_GZ -> tarUnpacker;
            case GZIP -> gzipUnpacker;
        };
    }

}
