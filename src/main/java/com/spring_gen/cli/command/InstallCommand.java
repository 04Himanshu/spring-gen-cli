package com.spring_gen.cli.command;

import com.spring_gen.cli.SpringGenCLI;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * Subcommand: {@code spring-gen install}
 * Copies the running {@code spring-gen.jar} into {@code ~/.spring-gen/bin},
 * creates an OS-native launcher script, and adds it to the user's PATH.
 */
@Command(
        name = "install",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        usageHelpAutoWidth = true,
        description = "Install spring-gen globally so it can be run from any directory.",
        footer = {
                "",
                "Examples:",
                "  java -jar spring-gen.jar install",
                "  java -jar spring-gen.jar install --dir D:\\Tools\\spring-gen",
                "  java -jar spring-gen.jar install --skip-path"
        }
)
public class InstallCommand implements Callable<Integer> {

    @Option(
            names = "--dir",
            paramLabel = "<dir>",
            description = "Target installation directory (default: ~/.spring-gen/bin)."
    )
    private Path installDir;

    @Option(
            names = {"--skip-path", "--no-path"},
            description = "Skip updating the user PATH environment variable."
    )
    private boolean skipPath;

    @Override
    public Integer call() {
        try {
            Path jarPath = resolveCurrentJar();
            Path targetDir = installDir != null
                    ? installDir.toAbsolutePath().normalize()
                    : Path.of(System.getProperty("user.home"), ".spring-gen", "bin");

            installTo(jarPath, targetDir, !skipPath);
            return 0;
        } catch (Exception e) {
            System.err.println("Installation failed: " + e.getMessage());
            return 1;
        }
    }

    /**
     * Installs {@code sourceJar} into {@code targetDir}, writes the launcher script,
     * and optionally registers {@code targetDir} on the user's PATH.
     */
    public void installTo(Path sourceJar, Path targetDir, boolean updatePath) throws IOException, InterruptedException {
        if (!Files.isRegularFile(sourceJar) || !sourceJar.toString().endsWith(".jar")) {
            throw new IOException("Must be executed from a packaged spring-gen.jar (found: " + sourceJar + ")");
        }

        Files.createDirectories(targetDir);

        Path targetJar = targetDir.resolve("spring-gen.jar");
        if (!sourceJar.toAbsolutePath().normalize().equals(targetJar.toAbsolutePath().normalize())) {
            Files.copy(sourceJar, targetJar, StandardCopyOption.REPLACE_EXISTING);
        }

        boolean isWindows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        if (isWindows) {
            Path cmdFile = targetDir.resolve("spring-gen.cmd");
            Files.writeString(cmdFile, """
                    @echo off
                    if exist "%~dp0spring-gen.jar.new" move /y "%~dp0spring-gen.jar.new" "%~dp0spring-gen.jar" >nul 2>&1
                    java -jar "%~dp0spring-gen.jar" %*
                    """, StandardCharsets.UTF_8);
            System.out.println("Installed launcher: " + cmdFile);
        } else {
            Path shFile = targetDir.resolve("spring-gen");
            Files.writeString(shFile, """
                    #!/bin/sh
                    exec java -jar "$(dirname "$0")/spring-gen.jar" "$@"
                    """, StandardCharsets.UTF_8);
            shFile.toFile().setExecutable(true, false);
            System.out.println("Installed launcher: " + shFile);
        }

        if (updatePath) {
            addToUserPath(targetDir, isWindows);
        }

        System.out.println("Installed JAR:      " + targetJar);
        System.out.println();
        System.out.println("Done! Open a new terminal and run from any directory:");
        System.out.println("  spring-gen create myapp --mysql --jwt --docker --swagger --ci");
    }

    private Path resolveCurrentJar() throws URISyntaxException {
        return Path.of(SpringGenCLI.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    }

    private void addToUserPath(Path targetDir, boolean isWindows) throws IOException, InterruptedException {
        String dirStr = targetDir.toAbsolutePath().normalize().toString();
        if (isWindows) {
            String psScript = String.format(
                    "$dir = '%s'; " +
                    "$p = [Environment]::GetEnvironmentVariable('Path', 'User'); " +
                    "if (($p -split ';') -notcontains $dir) { " +
                    "  $newP = (($p -replace ';$','') + ';' + $dir).TrimStart(';'); " +
                    "  [Environment]::SetEnvironmentVariable('Path', $newP, 'User'); " +
                    "  Write-Output 'Added to User PATH' " +
                    "} else { Write-Output 'Already in User PATH' }",
                    dirStr.replace("'", "''")
            );
            Process process = new ProcessBuilder("powershell", "-NoProfile", "-Command", psScript)
                    .inheritIO()
                    .start();
            int exit = process.waitFor();
            if (exit != 0) {
                throw new IOException("Failed to update Windows User PATH (exit code " + exit + ")");
            }
        } else {
            String exportLine = "export PATH=\"" + dirStr + ":$PATH\"";
            String home = System.getProperty("user.home");
            for (String rcName : new String[]{".bashrc", ".zshrc"}) {
                Path rcFile = Path.of(home, rcName);
                if (Files.exists(rcFile)) {
                    String content = Files.readString(rcFile, StandardCharsets.UTF_8);
                    if (!content.contains(dirStr)) {
                        Files.writeString(rcFile, content + System.lineSeparator() + exportLine + System.lineSeparator(), StandardCharsets.UTF_8);
                        System.out.println("Updated " + rcFile);
                    }
                }
            }
        }
    }
}
