package com.spring_gen.cli.command;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * Subcommand: {@code spring-gen upgrade}
 * Downloads the latest {@code spring-gen.jar} and updates the global installation in place.
 */
@Command(
        name = "upgrade",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        usageHelpAutoWidth = true,
        description = "Upgrade globally installed spring-gen.jar to the latest release.",
        footer = {
                "",
                "Examples:",
                "  spring-gen upgrade",
                "  spring-gen upgrade --dir D:\\Tools\\spring-gen"
        }
)
public class UpgradeCommand implements Callable<Integer> {

    private static final String DEFAULT_RELEASE_URL =
            "https://github.com/04Himanshu/spring-gen-cli/releases/latest/download/spring-gen.jar";

    @Option(
            names = "--url",
            paramLabel = "<url>",
            defaultValue = DEFAULT_RELEASE_URL,
            description = "Release JAR download URL (default: ${DEFAULT-VALUE})."
    )
    private String downloadUrl;

    @Option(
            names = "--dir",
            paramLabel = "<dir>",
            description = "Target installation directory (default: ~/.spring-gen/bin)."
    )
    private Path installDir;

    @Override
    public Integer call() {
        Path targetDir = installDir != null
                ? installDir.toAbsolutePath().normalize()
                : Path.of(System.getProperty("user.home"), ".spring-gen", "bin");
        Path targetJar = targetDir.resolve("spring-gen.jar");

        try {
            System.out.println("Downloading latest spring-gen.jar from " + downloadUrl + "...");
            Path tempJar = Files.createTempFile("spring-gen-upgrade-", ".jar");
            try {
                downloadJar(downloadUrl, tempJar);
                Files.createDirectories(targetDir);
                try {
                    Files.move(tempJar, targetJar, StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("Upgraded: " + targetJar);
                } catch (IOException moveEx) {
                    // On Windows, a running JAR is locked by the JVM; stage as .new for the launcher to swap
                    boolean isWindows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
                    if (!isWindows) {
                        throw moveEx;
                    }
                    Path stagedJar = targetDir.resolve("spring-gen.jar.new");
                    Files.move(tempJar, stagedJar, StandardCopyOption.REPLACE_EXISTING);
                    new ProcessBuilder(
                            "cmd", "/c",
                            "timeout /t 1 /nobreak >nul & move /y \"" + stagedJar + "\" \"" + targetJar + "\" >nul 2>&1"
                    ).start();
                    System.out.println("Upgraded (staged): " + targetJar);
                }
                return 0;
            } finally {
                Files.deleteIfExists(tempJar);
            }
        } catch (Exception e) {
            System.err.println("Upgrade failed: " + e.getMessage());
            return 1;
        }
    }

    private void downloadJar(String url, Path destination) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("User-Agent", "spring-gen-cli/0.1.0")
                .GET()
                .build();

        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Download failed with HTTP " + response.statusCode());
        }

        try (InputStream in = response.body()) {
            Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
