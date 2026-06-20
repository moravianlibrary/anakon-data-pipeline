package cz.trinera.anakon.data_importer.legacy.marc;

/**
 * Helper interface that ignores beginCollection and endCollection from MarcRecordListener
 */
@FunctionalInterface
public interface MarcRecordListener extends org.xbib.marc.MarcRecordListener {

    @Override
    default void beginCollection() {
        // does nothing
    }

    @Override
    default void endCollection() {
        // does nothing
    }

}
