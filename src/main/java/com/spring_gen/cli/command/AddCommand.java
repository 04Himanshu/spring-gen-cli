package com.spring_gen.cli.command;

import com.spring_gen.cli.core.PomMerger;
import com.spring_gen.cli.core.PomMerger.DependencyCoordinate;
import com.spring_gen.cli.core.SpringInitializrClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * Subcommand: {@code spring-gen add <deps> [options]}
 * Resolves Spring Initializr dependency IDs and injects them into an existing project's {@code pom.xml}.
 */
@Command(
        name = "add",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        usageHelpAutoWidth = true,
        description = "Add Spring Initializr dependencies to an existing Maven project.",
        footer = {
                "",
                "Examples:",
                "  spring-gen add data-jpa,postgresql,lombok",
                "  spring-gen add kafka redis",
                "  spring-gen add security --dir D:\\Projects\\myapp",
                "  spring-gen add ls",
                "  spring-gen add --list"
        }
)
public class AddCommand implements Callable<Integer> {

    private static final Logger log = LoggerFactory.getLogger(AddCommand.class);
    private static final String DEFAULT_BOOT_VERSION = "4.0.0";

    @Parameters(
            index = "0..*",
            arity = "0..*",
            paramLabel = "<deps>",
            split = ",",
            description = "Spring Initializr dependency ID(s) to add (e.g. data-jpa,postgresql,lombok), or 'ls' to list all."
    )
    private List<String> dependencies = List.of();

    @Option(
            names = {"-l", "--list"},
            description = "List available Spring Initializr dependency IDs (optionally filter by keyword)."
    )
    private boolean list;

    @Option(
            names = {"-d", "--dir"},
            paramLabel = "<dir>",
            defaultValue = ".",
            description = "Project directory containing pom.xml (default: current directory)."
    )
    private Path projectDir;

    @Option(
            names = {"-b", "--boot"},
            paramLabel = "<version>",
            description = "Override Spring Boot version (default: detected from pom.xml or 4.0.0)."
    )
    private String springBootVersion;

    @Option(
            names = "--no-resolve",
            description = "Skip running './mvnw dependency:resolve' after updating pom.xml."
    )
    private boolean noResolve;

    @Override
    public Integer call() {
        if (list) {
            String keyword = dependencies.isEmpty() ? null : String.join(" ", dependencies);
            return DepsCommand.printDependencies(keyword);
        }

        if (dependencies.isEmpty()) {
            System.err.println("Error: Specify at least one dependency ID, or use 'spring-gen add ls' / '--list'.");
            return 2;
        }

        if ("ls".equalsIgnoreCase(dependencies.get(0).trim()) && dependencies.size() <= 2) {
            String keyword = dependencies.size() == 2 ? dependencies.get(1) : null;
            return DepsCommand.printDependencies(keyword);
        }
        Path pomFile = projectDir.toAbsolutePath().normalize().resolve("pom.xml");
        if (!Files.exists(pomFile)) {
            System.err.println("Error: pom.xml not found at " + pomFile);
            return 1;
        }

        try {
            PomMerger pomMerger = new PomMerger();
            String bootVersion = (springBootVersion != null && !springBootVersion.isBlank())
                    ? springBootVersion
                    : pomMerger.readSpringBootVersion(pomFile, DEFAULT_BOOT_VERSION);

            SpringInitializrClient client = new SpringInitializrClient();
            String pomXml = client.fetchPomXml(bootVersion, dependencies);
            List<DependencyCoordinate> resolved = pomMerger.parseDependencies(pomXml);

            int addedCount = 0;
            for (DependencyCoordinate coord : resolved) {
                if (pomMerger.addDependencyIfMissing(pomFile, coord)) {
                    String scopeSuffix = (coord.scope() != null && !coord.scope().isBlank())
                            ? " (" + coord.scope() + ")"
                            : "";
                    System.out.println("Added: " + coord.groupId() + ":" + coord.artifactId() + scopeSuffix);
                    addedCount++;
                }
            }

            if (addedCount == 0) {
                System.out.println("No new dependencies added (all already present in " + pomFile + ").");
                return 0;
            }

            System.out.println("Updated " + pomFile + ".");
            if (!noResolve) {
                return resolveDependencies(pomFile.getParent());
            }
            return 0;
        } catch (Exception e) {
            log.error("Failed to add dependencies: {}", e.getMessage(), e);
            System.err.println("Error: " + e.getMessage());
            return 1;
        }
    }

    private int resolveDependencies(Path projectRoot) throws IOException, InterruptedException {
        boolean isWindows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        List<String> command;
        if (isWindows && Files.exists(projectRoot.resolve("mvnw.cmd"))) {
            command = List.of("cmd", "/c", "mvnw.cmd", "dependency:resolve");
        } else if (!isWindows && Files.exists(projectRoot.resolve("mvnw"))) {
            command = List.of("./mvnw", "dependency:resolve");
        } else if (isWindows) {
            command = List.of("cmd", "/c", "mvn", "dependency:resolve");
        } else {
            command = List.of("mvn", "dependency:resolve");
        }

        System.out.println("Resolving dependencies (" + String.join(" ", command) + ")...");
        Process process = new ProcessBuilder(command)
                .directory(projectRoot.toFile())
                .inheritIO()
                .start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            System.err.println("Warning: dependency resolution exited with code " + exitCode + ".");
        }
        return exitCode;
    }
}
