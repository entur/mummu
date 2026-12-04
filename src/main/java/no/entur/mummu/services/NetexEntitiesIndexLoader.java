package no.entur.mummu.services;

import org.entur.netex.NetexParser;
import org.entur.netex.index.api.NetexEntitiesIndex;
import org.entur.netex.index.impl.NetexEntitiesIndexImpl;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class NetexEntitiesIndexLoader {
    private static final Logger log = LoggerFactory.getLogger(NetexEntitiesIndexLoader.class);
    private final NetexEntitiesIndex netexEntitiesIndex;
    private final NetexParser parser = new NetexParser();

    /**
     * @param dataFile path of the NeTEx zip to parse. Without a data URL this may be a comma-separated list
     *                 of local zip files. With data URLs it is the download target of the first URL; further
     *                 URLs are downloaded next to it with an index suffix (netex_data-1.zip, netex_data-2.zip, ...).
     * @param dataUrl  optional comma-separated list of URLs to NeTEx zip files. All files are parsed into the
     *                 same index, in the given order.
     */
    @Autowired
    public NetexEntitiesIndexLoader(@Value("${no.entur.mummu.data-file}") String dataFile,
                                    @Value("${no.entur.mummu.data-url:}") String dataUrl) throws IOException {
        List<Path> files = resolveDataFiles(dataFile, dataUrl);
        NetexEntitiesIndex index = new NetexEntitiesIndexImpl();
        LocalDateTime earliestPublicationTimestamp = null;
        for (Path file : files) {
            long now = System.currentTimeMillis();
            parser.parse(file.toString(), index);
            log.info("Parsed NeTEx file {} in {} ms", file, System.currentTimeMillis() - now);
            earliestPublicationTimestamp = earliest(earliestPublicationTimestamp, index.getPublicationTimestamp());
        }
        index.setPublicationTimestamp(earliestPublicationTimestamp);
        netexEntitiesIndex = index;
    }

    public NetexEntitiesIndexLoader(String dataFile) throws IOException {
        this(dataFile, "");
    }

    static List<Path> resolveDataFiles(String dataFile, String dataUrl) throws IOException {
        List<String> urls = splitList(dataUrl);
        if (urls.isEmpty()) {
            List<Path> files = splitList(dataFile).stream().map(Path::of).toList();
            if (files.isEmpty()) {
                throw new IllegalArgumentException("no.entur.mummu.data-file must be set");
            }
            return files;
        }
        Path base = Path.of(dataFile.trim());
        List<Path> files = new ArrayList<>();
        for (int i = 0; i < urls.size(); i++) {
            Path target = i == 0 ? base : indexedPath(base, i);
            download(URI.create(urls.get(i)), target);
            files.add(target);
        }
        return files;
    }

    static Path indexedPath(Path base, int index) {
        String name = base.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String indexed = dot > 0
                ? name.substring(0, dot) + "-" + index + name.substring(dot)
                : name + "-" + index;
        return base.resolveSibling(indexed);
    }

    private static LocalDateTime earliest(LocalDateTime current, LocalDateTime candidate) {
        if (current == null) {
            return candidate;
        }
        return candidate != null && candidate.isBefore(current) ? candidate : current;
    }

    private static List<String> splitList(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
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
