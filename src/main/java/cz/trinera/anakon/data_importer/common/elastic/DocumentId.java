package cz.trinera.anakon.data_importer.common.elastic;

public final class DocumentId {

    private DocumentId() {
    }

    public static String of(String library, String base, String recordId) {
        return library + ":" + base + ":" + recordId;
    }

}
