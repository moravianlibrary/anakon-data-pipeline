package cz.trinera.anakon.data_importer.download;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import cz.trinera.anakon.data_importer.common.TestInjectorFactory;
import cz.trinera.anakon.data_importer.common.inject.GuiceCliFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.net.URI;
import java.nio.file.Path;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static picocli.CommandLine.ExitCode;

/**
 * WireMockTest starts a local server and serves files from src/test/resources/__files automatically
 */
@WireMockTest
class DownloadCommandTest {

    @TempDir
    Path tempOutputDir;

    @Test
    void call_givenCompressedFile_downloadsAndExtractCorrectly(WireMockRuntimeInfo wm) {
        String url = hostFile(wm, "aut_ch.xml.gz");
        CommandLine cmd = initCommandLine(DownloadCommand.class);

        int exitCode = cmd.execute(
                "--url", url,
                "--output", tempOutputDir.toString()
        );

        assertThat(exitCode).isEqualTo(ExitCode.OK);
        assertThat(tempOutputDir.resolve("aut_ch.xml"))
                .exists()
                .isRegularFile();
    }

    private static String hostFile(WireMockRuntimeInfo wm, String fileName) {
        stubFor(get("/data/" + fileName).willReturn(ok().withBodyFile(fileName)));

        return URI.create(wm.getHttpBaseUrl()).resolve("/data/" + fileName).toString();
    }

    private static CommandLine initCommandLine(Class<?> command) {
        GuiceCliFactory guiceCliFactory = new GuiceCliFactory(TestInjectorFactory.createInjector());
        return new CommandLine(command, guiceCliFactory);
    }

}