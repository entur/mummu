package no.entur.mummu.services;

import org.entur.netex.NetexParser;
import org.entur.netex.index.api.NetexEntitiesIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;

@Component
public class NetexEntitiesIndexLoader {
    private static final Logger log = LoggerFactory.getLogger(NetexEntitiesIndexLoader.class);
    private final NetexEntitiesIndex netexEntitiesIndex;
    private final NetexParser parser = new NetexParser();

    @Autowired
    public NetexEntitiesIndexLoader(@Value("${no.entur.mummu.data-file}") String dataFile,
                                    @Value("${no.entur.mummu.data-url:}") String dataUrl) throws IOException {
        if (!dataUrl.isBlank()) {
            download(URI.create(dataUrl), Path.of(dataFile));
        }
        long now = System.currentTimeMillis();
        netexEntitiesIndex = parser.parse(dataFile);
        log.info("Parsed NeTEx file in {} ms", System.currentTimeMillis() - now);
    }

    public NetexEntitiesIndexLoader(String dataFile) throws IOException {
        this(dataFile, "");
    }

    static void download(URI uri, Path target) throws IOException {
        long now = System.currentTimeMillis();
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(10)).build();
        HttpResponse<Path> response;
        try (HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(30))
                .build()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofFile(target,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while downloading " + uri, e);
        }
        if (response.statusCode() != 200) {
            Files.deleteIfExists(target);
            throw new IOException("Downloading " + uri + " failed with HTTP " + response.statusCode());
        }
        log.info("Downloaded {} ({} bytes) in {} ms", uri, Files.size(target), System.currentTimeMillis() - now);
    }

    public NetexEntitiesIndex getNetexEntitiesIndex() {
        return netexEntitiesIndex;
    }

    public void updateWithPublicationDeliveryStream(InputStream publicationDeliveryStream) {
        long now = System.currentTimeMillis();
        parser.parse(publicationDeliveryStream, netexEntitiesIndex);
        log.info("Parsed NeTEx stream in {} ms", System.currentTimeMillis() - now);
    }
}
