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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetexEntitiesIndexLoaderTest {
    private static final Path FIXTURE = Path.of("src/test/resources/IntegrationTestFixture.xml.zip");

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
}
