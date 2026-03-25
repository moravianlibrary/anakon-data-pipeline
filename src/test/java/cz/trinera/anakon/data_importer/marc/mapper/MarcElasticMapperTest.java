package cz.trinera.anakon.data_importer.marc.mapper;

import cz.trinera.anakon.data_importer.infra.elastic.ElasticDocument;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.xbib.marc.MarcRecord;

import java.io.IOException;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MarcElasticMapperTest {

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
        MarcElasticAutoFixer autoFixer = new MarcElasticAutoFixer(library, base);
        MarcElasticMapper mapper = new MarcElasticMapper(library, base, Set.of("FMT"), autoFixer);

        ElasticDocument document = mapper.toDocument(marcRecord, source);

        ElasticDocument expected = Utils.readElasticDocumentFromFile(snapshotFile);
        assertThat(document.id()).isEqualTo(expected.id());
        assertThat(document.data())
                .usingRecursiveComparison()
                .ignoringFields("_import_timestamp")
                .isEqualTo(expected.data());
    }
}