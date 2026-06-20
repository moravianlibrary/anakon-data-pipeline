package cz.trinera.anakon.data_importer.legacy;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.DeleteByQueryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.trinera.anakon.data_importer.legacy.cli.AnakonCli;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;
import java.util.Properties;

public class Main {

    record TestCase(String name, String library, String base, Path inputPath, Path outputPath, Charset encoding, int recordPerFile) {}

    private static final Map<String, TestCase> testCases = Map.of(
            "all_rec", new TestCase(
                    "all_rec",
                    "test-importer",
                    "VUT01",
                    Paths.get("data/all_rec/vut01.bib"),
                    Paths.get("data/all_rec/split/"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "aut", new TestCase(
                    "aut",
                    "test-importer",
                    "AUT",
                    Paths.get("data/aut/aut.xml"),
                    Paths.get("data/aut/split/"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "mzk01", new TestCase(
                    "mzk",
                    "test-importer",
                    "MZK01",
                    Paths.get("data/download/mzk-full/mzk01all-z30.iso"),
                    Paths.get("data/download/mzk-full/split/mzk01"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "mzk03", new TestCase(
                    "mzk",
                    "test-importer",
                    "MZK03",
                    Paths.get("data/check/mzk03all-z30.iso"),
                    Paths.get("data/check/split/mzk03/"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "nkc", new TestCase(
                    "nkc",
                    "test-importer",
                    "NKC",
                    Paths.get("data/nkc/nkc.xml"),
                    Paths.get("data/nkc/split/"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "sck", new TestCase(
                    "sck",
                    "test-importer",
                    "SCK",
                    Paths.get("data/sck/sck.xml"),
                    Paths.get("data/sck/split/"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "skc", new TestCase(
                    "skc",
                    "test-importer",
                    "SKC",
                    Paths.get("data/skc/skc.xml"),
                    Paths.get("data/skc/split/"),
                    StandardCharsets.UTF_8,
                    50_000
            ),
            "vut01", new TestCase(
                    "vut",
                    "test-importer",
                    "VUT01",
                    Paths.get("data/vut01/vut01.m21"),
                    Paths.get("data/vut01/split/"),
                    StandardCharsets.UTF_8,
                    50_000
            )
    );

    public static void main(String[] args) throws Exception {
        deleteLibrary("OPENDATA");

        //run(testCases.get("mzk01"));
    }

    static void run(TestCase testCase) throws Exception {

        //runIndex(new TestCase("sbp01", "sbp01", "SBP01", null, Path.of("data/download/full-25-03-2026/sbp01all.iso"), StandardCharsets.UTF_8, 0));

        /*
        if (false)
            runSplit(testCase);

        if (true)
            runIndex(testCase);

        if (false)
            indexAleph(testCase, "AUT");

         */

        //if (false)
            //deleteLibrary("mzk");

        //deleteBase("mzk", "MZK01");
        //deleteBase("mzk", "MZK03");
        //deleteBase("mzk", "CZT01");
        //deleteBase("mzk", "SBP01");
        //deleteBase("mzk", "MZK11");

        //if (false)
        //    downloadMzk();
    }

    private static void runSplit(TestCase testCase) {
        new CommandLine(new AnakonCli()).execute(
                "split",
                "-i", testCase.inputPath.toString(),
                "-o", testCase.outputPath.toString(),
                "-r", String.valueOf(testCase.recordPerFile)
        );
    }

    private static void runIndex(TestCase testCase) {
        new CommandLine(new AnakonCli()).execute(
                "index",
                "local",
                "-l", testCase.library,
                "-b", testCase.base,
                "-c", "src/main/resources/config.properties",
                "-i", testCase.outputPath.toString()
        );
    }

    private static void indexAleph(TestCase testCase, String set) {
        new CommandLine(new AnakonCli()).execute(
                "index",
                "aleph",
                "-l", testCase.library,
                "-b", testCase.base,
                "-c", "config.properties",
                "-s", set
        );
    }

    private static void deleteLibrary(String library) throws IOException {
        Properties properties = Utils.loadProperties();
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());

        DeleteByQueryResponse response = elasticClient.deleteByQuery(d -> d
                .index(properties.getProperty("es.index"))
                .query(q -> q
                        .term(t -> t
                                .field("library.keyword").value(library)
                        )
                )
        );

        Utils.stopElasticsearchClient(elasticClient);

        System.out.println("Deleted: " + (response.deleted() != null ? response.deleted().intValue() : 0));
    }

    private static void deleteBase(String library, String base) throws IOException {
        Properties properties = Utils.loadProperties();
        ElasticsearchClient elasticClient = Utils.createElasticClient(properties, new ObjectMapper());

        DeleteByQueryResponse response = elasticClient.deleteByQuery(d -> d
                .index(properties.getProperty("es.index"))
                .query(q -> q
                        .bool(b -> b
                                .must(m -> m.term(t -> t.field("library.keyword").value(library)))
                                .must(m -> m.term(t -> t.field("base.keyword").value(base)))
                        )
                )
        );

        Utils.stopElasticsearchClient(elasticClient);

        System.out.println("Deleted: " + (response.deleted() != null ? response.deleted().intValue() : 0));
    }

}