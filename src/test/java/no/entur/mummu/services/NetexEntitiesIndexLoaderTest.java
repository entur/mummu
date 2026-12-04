package no.entur.mummu.services;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetexEntitiesIndexLoaderTest {
    private static final Path FIXTURE = Path.of("src/test/resources/IntegrationTestFixture.xml.zip");
    private static final Path SECOND_FIXTURE = Path.of("src/test/resources/no/entur/mummu/updater/UpdateBaseFixture.xml.zip");

    @TempDir
    Path tempDir;

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        byte[] fixture = Files.readAllBytes(FIXTURE);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/data.zip", exchange -> {
            exchange.sendResponseHeaders(200, fixture.length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(fixture);
            }
        });
        byte[] secondFixture = Files.readAllBytes(SECOND_FIXTURE);
        server.createContext("/second.zip", exchange -> {
            exchange.sendResponseHeaders(200, secondFixture.length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(secondFixture);
            }
        });
        server.createContext("/missing.zip", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void downloadsAndParsesDataUrl() throws IOException {
        Path target = tempDir.resolve("netex_data.zip");

        NetexEntitiesIndexLoader loader = new NetexEntitiesIndexLoader(target.toString(), baseUrl + "/data.zip");

        assertTrue(Files.exists(target));
        assertFalse(loader.getNetexEntitiesIndex().getStopPlaceIndex().getLatestVersions().isEmpty());
    }

    @Test
    void replacesLargerExistingFile() throws IOException {
        Path target = tempDir.resolve("netex_data.zip");
        Files.write(target, new byte[(int) Files.size(FIXTURE) * 2]);

        new NetexEntitiesIndexLoader(target.toString(), baseUrl + "/data.zip");

        assertEquals(Files.size(FIXTURE), Files.size(target));
    }

    @Test
    void failsWhenDownloadFails() {
        Path target = tempDir.resolve("netex_data.zip");

        assertThrows(IOException.class, () -> new NetexEntitiesIndexLoader(target.toString(), baseUrl + "/missing.zip"));
        assertFalse(Files.exists(target));
    }

    @Test
    void downloadsAndParsesMultipleDataUrlsIntoOneIndex() throws IOException {
        Path target = tempDir.resolve("netex_data.zip");

        NetexEntitiesIndexLoader loader = new NetexEntitiesIndexLoader(target.toString(),
                baseUrl + "/data.zip, " + baseUrl + "/second.zip");

        assertTrue(Files.exists(target));
        assertTrue(Files.exists(tempDir.resolve("netex_data-1.zip")));
        Set<String> expected = new HashSet<>(stopPlaceIds(new NetexEntitiesIndexLoader(FIXTURE.toString())));
        expected.addAll(stopPlaceIds(new NetexEntitiesIndexLoader(SECOND_FIXTURE.toString())));
        assertEquals(expected, stopPlaceIds(loader));
    }

    @Test
    void parsesMultipleLocalDataFilesWithoutUrl() throws IOException {
        NetexEntitiesIndexLoader loader = new NetexEntitiesIndexLoader(FIXTURE + "," + SECOND_FIXTURE, "");

        Set<String> expected = new HashSet<>(stopPlaceIds(new NetexEntitiesIndexLoader(FIXTURE.toString())));
        expected.addAll(stopPlaceIds(new NetexEntitiesIndexLoader(SECOND_FIXTURE.toString())));
        assertEquals(expected, stopPlaceIds(loader));
    }

    @Test
    void keepsEarliestPublicationTimestampAcrossFiles() throws IOException {
        LocalDateTime first = new NetexEntitiesIndexLoader(FIXTURE.toString()).getNetexEntitiesIndex().getPublicationTimestamp();
        LocalDateTime second = new NetexEntitiesIndexLoader(SECOND_FIXTURE.toString()).getNetexEntitiesIndex().getPublicationTimestamp();
        LocalDateTime earliest = first.isBefore(second) ? first : second;
        assertNotEquals(first, second);

        assertEquals(earliest, new NetexEntitiesIndexLoader(FIXTURE + "," + SECOND_FIXTURE, "")
                .getNetexEntitiesIndex().getPublicationTimestamp());
        assertEquals(earliest, new NetexEntitiesIndexLoader(SECOND_FIXTURE + "," + FIXTURE, "")
                .getNetexEntitiesIndex().getPublicationTimestamp());
    }

    @Test
    void failsWhenAnyOfMultipleDownloadsFails() {
        Path target = tempDir.resolve("netex_data.zip");

        assertThrows(IOException.class, () -> new NetexEntitiesIndexLoader(target.toString(),
                baseUrl + "/data.zip," + baseUrl + "/missing.zip"));
        assertFalse(Files.exists(tempDir.resolve("netex_data-1.zip")));
    }

    @Test
    void indexedPathKeepsExtension() {
        assertEquals(Path.of("/tmp/netex_data-2.zip"), NetexEntitiesIndexLoader.indexedPath(Path.of("/tmp/netex_data.zip"), 2));
        assertEquals(Path.of("/tmp/data-1"), NetexEntitiesIndexLoader.indexedPath(Path.of("/tmp/data"), 1));
    }

    private static Set<String> stopPlaceIds(NetexEntitiesIndexLoader loader) {
        return loader.getNetexEntitiesIndex().getStopPlaceIndex().getLatestVersions().stream()
                .map(sp -> sp.getId())
                .collect(Collectors.toSet());
    }
}
