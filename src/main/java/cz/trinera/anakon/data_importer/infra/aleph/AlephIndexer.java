package cz.trinera.anakon.data_importer.infra.aleph;

import cz.trinera.anakon.data_importer.marc.MarcRecordListener;
import cz.trinera.anakon.data_importer.marc.indexer.MarcRecordIndexer;
import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.Marc;
import org.xbib.marc.xml.MarcContentHandler;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
        log.info("Processing set: {}", set);

        String alephXml = alephClient.listRecords(set);
        processAlephXml(alephXml);

        Optional<String> resumationToken = readResumationToken(alephXml);
        while (resumationToken.isPresent()) {
            log.info("Resuming from token: {}", resumationToken.get());
            alephXml = alephClient.listNextRecords(resumationToken.get());

            processAlephXml(alephXml);

            resumationToken = readResumationToken(alephXml);
        }
    }

    public void processSet(String set, LocalDateTime from) throws IOException, URISyntaxException, InterruptedException {
        Optional<String> resumationToken = Optional.of(toResumationToken(set, from));
        while (resumationToken.isPresent()) {
            log.info("Resuming from token: {}", resumationToken.get());
            String alephXml = alephClient.listNextRecords(resumationToken.get());

            processAlephXml(alephXml);

            resumationToken = readResumationToken(alephXml);
        }
    }

    private void processAlephXml(String xml) throws IOException {
        Marc marc = Marc.builder()
                .setInputStream(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))
                .setContentHandler(new MarcContentHandler()
                        .setFormat(MARCXCHANGE_FORMAT)
                        .setType(BIBLIOGRAPHIC_TYPE)
                        .setMarcRecordListener((MarcRecordListener) record -> recordIndexer.processRecord(record, "aleph"))
                )
                .build();

        marc.xmlReader().parse();
    }

    private Optional<String> readResumationToken(String xml) {
        return new Scanner(xml)
                .findAll("<resumptionToken[^>]*>([^<]+)</resumptionToken>")
                .map(match -> match.group(1))
                .findFirst();
    }

    private String toResumationToken(String set, LocalDateTime fromTime) {
        String dateStr = fromTime.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        String paddedDate = String.format("%-30s", dateStr).replace(' ', '9');

        return String.format("%s%s:%sM", paddedDate, set, set);
    }

}
