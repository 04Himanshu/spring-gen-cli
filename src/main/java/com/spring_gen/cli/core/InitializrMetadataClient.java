package com.spring_gen.cli.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fetches, caches, and queries Spring Initializr dependency metadata.
 */
public class InitializrMetadataClient {

    private static final Logger log = LoggerFactory.getLogger(InitializrMetadataClient.class);
    private static final String METADATA_URL = "https://start.spring.io/metadata/client";
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    public record DependencyInfo(String id, String name, String description) {}

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String metadataUrl;
    private final Path cacheFile;
    private final HttpClient httpClient;

    public InitializrMetadataClient() {
        this(METADATA_URL, Path.of(System.getProperty("user.home"), ".spring-gen", "cache", "initializr-metadata.json"));
    }

    public InitializrMetadataClient(String metadataUrl, Path cacheFile) {
        this.metadataUrl = metadataUrl;
        this.cacheFile = cacheFile;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Returns all dependencies indexed by their Spring Initializr ID.
     */
    public Map<String, DependencyInfo> getDependencies() throws IOException, InterruptedException {
        String json = loadMetadataJson();
        return parseDependencies(json);
    }

    /**
     * Searches dependencies by ID, name, or description (case-insensitive).
     */
    public List<DependencyInfo> search(String keyword) throws IOException, InterruptedException {
        String query = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        Map<String, DependencyInfo> all = getDependencies();
        if (query.isEmpty()) {
            return new ArrayList<>(all.values());
        }
        List<DependencyInfo> matches = new ArrayList<>();
        for (DependencyInfo info : all.values()) {
            if (info.id().toLowerCase(Locale.ROOT).contains(query)
                    || info.name().toLowerCase(Locale.ROOT).contains(query)
                    || info.description().toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(info);
            }
        }
        return matches;
    }

    /**
     * Validates requested dependency IDs against Initializr metadata.
     * Throws {@link IllegalArgumentException} with suggestions if any ID is unknown.
     */
    public void validateDependencies(Collection<String> requestedIds) throws IOException, InterruptedException {
        if (requestedIds == null || requestedIds.isEmpty()) {
            return;
        }
        Map<String, DependencyInfo> available = getDependencies();
        List<String> invalid = new ArrayList<>();
        for (String id : requestedIds) {
            if (!available.containsKey(id)) {
                invalid.add(id);
            }
        }
        if (!invalid.isEmpty()) {
            StringBuilder msg = new StringBuilder("Unknown Spring Initializr dependency ID(s): ")
                    .append(String.join(", ", invalid));
            for (String bad : invalid) {
                List<String> suggestions = available.keySet().stream()
                        .filter(k -> k.contains(bad.toLowerCase(Locale.ROOT)) || bad.toLowerCase(Locale.ROOT).contains(k))
                        .limit(5)
                        .toList();
                if (!suggestions.isEmpty()) {
                    msg.append("\n  Did you mean for '").append(bad).append("': ").append(String.join(", ", suggestions));
                }
            }
            msg.append("\nRun 'spring-gen deps <keyword>' to list valid dependency IDs.");
            throw new IllegalArgumentException(msg.toString());
        }
    }

    Map<String, DependencyInfo> parseDependencies(String json) throws IOException {
        JsonNode root = objectMapper.readTree(json);
        JsonNode groups = root.path("dependencies").path("values");
        Map<String, DependencyInfo> result = new LinkedHashMap<>();

        for (JsonNode group : groups) {
            for (JsonNode item : group.path("values")) {
                String id = item.path("id").asText("");
                if (!id.isEmpty()) {
                    String name = item.path("name").asText(id);
                    String description = item.path("description").asText("");
                    result.put(id, new DependencyInfo(id, name, description));
                }
            }
        }
        return result;
    }

    private String loadMetadataJson() throws IOException, InterruptedException {
        if (Files.exists(cacheFile)) {
            Instant modified = Files.getLastModifiedTime(cacheFile).toInstant();
            if (modified.plus(CACHE_TTL).isAfter(Instant.now())) {
                return Files.readString(cacheFile, StandardCharsets.UTF_8);
            }
        }

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(metadataUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/vnd.initializr.v2.2+json")
                    .header("User-Agent", "spring-gen-cli/0.1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                Files.createDirectories(cacheFile.getParent());
                Files.writeString(cacheFile, response.body(), StandardCharsets.UTF_8);
                return response.body();
            }
            throw new IOException("Metadata endpoint returned HTTP " + response.statusCode());
        } catch (IOException | InterruptedException e) {
            if (Files.exists(cacheFile)) {
                log.warn("Using cached Initializr metadata ({})", e.getMessage());
                return Files.readString(cacheFile, StandardCharsets.UTF_8);
            }
            throw e;
        }
    }
}
