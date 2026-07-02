package cz.trinera.anakon.data_importer.download.archive;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
public enum ArchiveFormat {
    ZIP("zip"),
    GZIP("gz"),
    TAR("tar"),
    TAR_GZ("tar.gz");

    private String extension;

    public static ArchiveFormat fromExtension(String extension) {
        if (extension != null) {
            for (ArchiveFormat format : ArchiveFormat.values()) {
                if (extension.equals(format.extension))
                    return format;
            }
        }
        throw new IllegalArgumentException("Unknown archive format for extension: " + extension);
    }

}
