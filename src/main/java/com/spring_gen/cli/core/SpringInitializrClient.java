package com.spring_gen.cli.core;

import com.spring_gen.cli.model.ProjectConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Downloads and extracts a base Spring Boot project from Spring Initializr (start.spring.io).
 */
public class SpringInitializrClient {

    private static final Logger log = LoggerFactory.getLogger(SpringInitializrClient.class);
    private static final String INITIALIZR_URL = "https://start.spring.io/starter.zip";

    private final HttpClient httpClient;
    private final String baseUrl;
    private final InitializrMetadataClient metadataClient;

    public SpringInitializrClient() {
        this(INITIALIZR_URL, new InitializrMetadataClient());
    }

    public SpringInitializrClient(String baseUrl, InitializrMetadataClient metadataClient) {
        this.baseUrl = baseUrl;
        this.metadataClient = metadataClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Fetches the starter ZIP from Spring Initializr and extracts it into {@code targetDir}.
     */
    public void fetchAndExtract(ProjectConfig config, Path targetDir) throws IOException, InterruptedException {
        validateCustomDependencies(config);
        String dependencies = buildDependencyList(config);
        String query = String.format(
                "type=maven-project&language=java&bootVersion=%s&baseDir=&groupId=%s&artifactId=%s&name=%s&packageName=%s&javaVersion=%s&dependencies=%s",
                encode(config.springBootVersion()),
                encode(config.groupId()),
                encode(config.artifactId()),
                encode(config.projectName()),
                encode(config.basePackage()),
                encode(config.javaVersion()),
                encode(dependencies)
        );

        URI uri = URI.create(baseUrl + "?" + query);
        log.info("Fetching base Spring Boot project from {}", uri);

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "spring-gen-cli/0.1.0")
                .GET()
                .build();

        HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Spring Initializr returned HTTP " + response.statusCode());
        }

        Files.createDirectories(targetDir);
        try (InputStream body = response.body(); ZipInputStream zis = new ZipInputStream(body)) {
            unzipSafely(zis, targetDir);
        }
    }

    private void validateCustomDependencies(ProjectConfig config) {
        if (config.dependencies() == null || config.dependencies().isEmpty()) {
            return;
        }
        List<String> cleaned = config.dependencies().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        if (cleaned.isEmpty()) {
            return;
        }
        try {
            metadataClient.validateDependencies(cleaned);
        } catch (IOException | InterruptedException e) {
            log.warn("Skipping dependency validation (metadata unavailable: {})", e.getMessage());
        }
    }

    public String buildDependencyList(ProjectConfig config) {
        Set<String> deps = new LinkedHashSet<>();
        if (!config.minimal()) {
            deps.addAll(List.of("web", "actuator", "validation"));
        }
        if (config.dependencies() != null) {
            for (String dep : config.dependencies()) {
                String trimmed = dep.trim();
                if (!trimmed.isEmpty()) {
                    deps.add(trimmed);
                }
            }
        }
        if (config.mysql()) {
            deps.add("data-jpa");
            deps.add("mysql");
            deps.add("flyway");
        }
        if (config.jwt()) {
            deps.add("security");
        }
        return String.join(",", deps);
    }

    /**
     * Fetches a generated {@code pom.xml} from Spring Initializr for the given Boot version and dependency IDs.
     */
    public String fetchPomXml(String springBootVersion, List<String> dependencies)
            throws IOException, InterruptedException {
        List<String> cleaned = dependencies == null ? List.of() : dependencies.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("At least one dependency ID is required.");
        }

        try {
            metadataClient.validateDependencies(cleaned);
        } catch (IOException | InterruptedException e) {
            log.warn("Skipping dependency validation (metadata unavailable: {})", e.getMessage());
        }

        String pomBaseUrl = baseUrl.endsWith("/starter.zip")
                ? baseUrl.substring(0, baseUrl.length() - "/starter.zip".length()) + "/pom.xml"
                : "https://start.spring.io/pom.xml";

        String query = String.format(
                "type=maven-project&language=java&bootVersion=%s&dependencies=%s",
                encode(springBootVersion),
                encode(String.join(",", cleaned))
        );

        URI uri = URI.create(pomBaseUrl + "?" + query);
        log.info("Resolving dependencies from {}", uri);

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "spring-gen-cli/0.1.0")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Spring Initializr returned HTTP " + response.statusCode());
        }
        return response.body();
    }

    private void unzipSafely(ZipInputStream zis, Path targetDir) throws IOException {
        Path normalizedRoot = targetDir.toAbsolutePath().normalize();
        ZipEntry entry;
        while ((entry = zis.getNextEntry()) != null) {
            Path resolved = normalizedRoot.resolve(entry.getName()).normalize();
            if (!resolved.startsWith(normalizedRoot)) {
                throw new IOException("Blocked unsafe ZIP entry: " + entry.getName());
            }
            if (entry.isDirectory()) {
                Files.createDirectories(resolved);
            } else {
                Files.createDirectories(resolved.getParent());
                Files.copy(zis, resolved);
            }
            zis.closeEntry();
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
