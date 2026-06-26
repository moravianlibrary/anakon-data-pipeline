package cz.trinera.anakon.data_importer.legacy.infra.aleph;

import cz.trinera.anakon.data_importer.legacy.marc.MarcRecordListener;
import cz.trinera.anakon.data_importer.legacy.marc.indexer.MarcRecordIndexer;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.Marc;
import org.xbib.marc.xml.MarcContentHandler;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Scanner;

import static org.xbib.marc.MarcXchangeConstants.BIBLIOGRAPHIC_TYPE;
import static org.xbib.marc.MarcXchangeConstants.MARCXCHANGE_FORMAT;

@Slf4j
public class AlephIndexer {

    private final AlephHttpClient alephClient;
    private final MarcRecordIndexer recordIndexer;

    public AlephIndexer(AlephHttpClient alephClient, MarcRecordIndexer recordIndexer) {
        this.alephClient = alephClient;
        this.recordIndexer = recordIndexer;
    }

    public void processSet(String set) throws IOException, URISyntaxException, InterruptedException {
        log.debug("Processing set: {}", set);

        try (InputStream alephXml = alephClient.listRecords(set)) {
            processAlephXml(alephXml);

            processNext(alephXml);
        }
    }

    public void processSet(String set, LocalDateTime from) throws IOException, URISyntaxException, InterruptedException {
        log.debug("Processing set: {}", set);

        try (InputStream alephXml = alephClient.listRecords(set, from)) {
            processAlephXml(alephXml);

            processNext(alephXml);
        }
    }

    private void processNext(InputStream alephXml) throws IOException, InterruptedException, URISyntaxException {
        Optional<String> resumationToken = readResumationToken(alephXml);
        while (resumationToken.isPresent()) {
            log.debug("Resuming from token: {}", resumationToken.get());
            try (InputStream nextAlephXml = alephClient.listNextRecords(resumationToken.get())) {
                processAlephXml(nextAlephXml);

                resumationToken = readResumationToken(nextAlephXml);
            }
        }
    }

    private void processAlephXml(InputStream xml) throws IOException {
        Marc marc = Marc.builder()
                .setInputStream(new ByteArrayInputStream(xml.readAllBytes()))
                .setContentHandler(new MarcContentHandler()
                        .setFormat(MARCXCHANGE_FORMAT)
                        .setType(BIBLIOGRAPHIC_TYPE)
                        .setMarcRecordListener((MarcRecordListener) record -> recordIndexer.processRecord(record, "aleph"))
                )
                .build();

        marc.xmlReader().parse();
    }

    private Optional<String> readResumationToken(InputStream xml) {
        return new Scanner(xml)
                .findAll("<resumptionToken[^>]*>([^<]+)</resumptionToken>")
                .map(match -> match.group(1))
                .findFirst();
    }

}
