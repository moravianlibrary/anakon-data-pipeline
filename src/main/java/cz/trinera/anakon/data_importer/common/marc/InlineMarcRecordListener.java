package cz.trinera.anakon.data_importer.common.marc;

import org.xbib.marc.MarcRecordListener;

/**
 * Helper interface that ignores beginCollection and endCollection from MarcRecordListener
 */
@FunctionalInterface
public interface InlineMarcRecordListener extends MarcRecordListener {

    @Override
    default void beginCollection() {
        // does nothing
    }

    @Override
    default void endCollection() {
        // does nothing
    }

}
