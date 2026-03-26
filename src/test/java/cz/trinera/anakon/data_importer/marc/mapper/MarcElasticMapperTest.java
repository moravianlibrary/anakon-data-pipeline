package cz.trinera.anakon.data_importer.marc.mapper;

class MarcElasticMapperTest {

    /*
    TODO: make this work

    @Disabled
    @ParameterizedTest
    @CsvSource({
            "mzk,MZK01,000000116",
            "mzk,MZK01,000326096"
    })
    void toDocument(String library, String base, String id) throws IOException {
        String source = String.format("/records/%s.json", id);
        String snapshotFile = String.format("/records/%s.snapshot.json", id);

        checkToDocument(source, library, base, snapshotFile);
    }

    private static void checkToDocument(String source, String library, String base, String snapshotFile) throws IOException {
        MarcRecord marcRecord = Utils.readRecordFromFile(source);
        MarcElasticMapper mapper = new MarcElasticMapper(library, base, Set.of("FMT"));

        ElasticDocument document = mapper.toDocument(marcRecord, source);

        ElasticDocument expected = Utils.readElasticDocumentFromFile(snapshotFile);
        assertThat(document.id()).isEqualTo(expected.id());
        assertThat(document.data())
                .usingRecursiveComparison()
                .ignoringFields("_import_timestamp")
                .isEqualTo(expected.data());
    }
     */

}