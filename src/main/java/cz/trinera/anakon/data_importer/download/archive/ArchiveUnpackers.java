package cz.trinera.anakon.data_importer.download.archive;

import cz.trinera.anakon.data_importer.download.archive.unpack.GzipUnpacker;
import cz.trinera.anakon.data_importer.download.archive.unpack.TarUnpacker;
import cz.trinera.anakon.data_importer.download.archive.unpack.ZipUnpacker;
import jakarta.inject.Inject;

import java.nio.file.Path;

public class ArchiveUnpackers {

    @Inject ArchiveDetector archiveDetector;

    public ArchiveUnpacker resolveUnpacker(Path archivePath) throws Exception {
        ArchiveFormat archiveFormat = archiveDetector.detectFormat(archivePath);

        return switch (archiveFormat) {
            case ZIP -> new ZipUnpacker();
            case TAR, TAR_GZ -> new TarUnpacker();
            case GZIP -> new GzipUnpacker();
        };
    }

}
