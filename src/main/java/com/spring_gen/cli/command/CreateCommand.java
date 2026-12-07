package com.spring_gen.cli.command;

import com.spring_gen.cli.core.ProjectGenerator;
import com.spring_gen.cli.model.ProjectConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Subcommand: {@code spring-gen create <projectName> [options]}
 */
@Command(
        name = "create",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        usageHelpAutoWidth = true,
        description = "Create a new production-ready Spring Boot application.",
        footer = {
                "",
                "Examples:",
                "  spring-gen create myapp -d data-jpa,postgresql,lombok",
                "  spring-gen create myapp --mysql --jwt --docker --swagger --ci",
                "  spring-gen create myapp -d web,lombok --minimal -o D:\\Projects"
        }
)
public class CreateCommand implements Callable<Integer> {

    private static final Logger log = LoggerFactory.getLogger(CreateCommand.class);

    @Parameters(index = "0", paramLabel = "<name>", description = "Name of the project and target directory.")
    private String projectName;

    @ArgGroup(exclusive = false, heading = "%nProject Configuration:%n")
    private ProjectOptions projectOptions = new ProjectOptions();

    @ArgGroup(exclusive = false, heading = "%nDependencies:%n")
    private DependencyOptions dependencyOptions = new DependencyOptions();

    @ArgGroup(exclusive = false, heading = "%nEnterprise Features:%n")
    private FeatureOptions featureOptions = new FeatureOptions();

    static class ProjectOptions {
        @Option(names = {"-g", "--group"}, paramLabel = "<groupId>", defaultValue = "com.devata", description = "Maven groupId (default: ${DEFAULT-VALUE}).")
        String groupId = "com.devata";

        @Option(names = {"-j", "--java"}, paramLabel = "<version>", defaultValue = "25", description = "Java version (default: ${DEFAULT-VALUE}).")
        String javaVersion = "25";

        @Option(names = {"-b", "--boot"}, paramLabel = "<version>", defaultValue = "4.0.0", description = "Spring Boot version (default: ${DEFAULT-VALUE}).")
        String springBootVersion = "4.0.0";

        @Option(names = {"-o", "--output"}, paramLabel = "<dir>", defaultValue = ".", description = "Parent directory to generate the project in (default: current directory).")
        Path outputDir = Path.of(".");
    }

    static class DependencyOptions {
        @Option(
                names = {"-d", "--deps", "--dependencies"},
                paramLabel = "<ids>",
                split = ",",
                description = "Comma-separated Spring Initializr dependency IDs (e.g. web,data-jpa,postgresql,lombok). Run 'spring-gen deps' to list all."
        )
        List<String> dependencies = List.of();

        @Option(
                names = "--minimal",
                description = "Skip default dependencies (web, actuator, validation) and use only specified dependencies/flags."
        )
        boolean minimal;
    }

    static class FeatureOptions {
        @Option(names = "--mysql", description = "Include MySQL, Spring Data JPA, and Flyway migrations.")
        boolean mysql;

        @Option(names = "--jwt", description = "Include Spring Security with stateless JWT authentication.")
        boolean jwt;

        @Option(names = "--docker", description = "Include multi-stage Dockerfile and docker-compose.yml.")
        boolean docker;

        @Option(names = "--swagger", description = "Include OpenAPI / Swagger UI configuration.")
        boolean swagger;

        @Option(names = "--ci", description = "Include GitHub Actions CI workflow.")
        boolean ci;
    }

    @Override
    public Integer call() {
        if (projectName == null || projectName.isBlank()
                || projectName.contains("/") || projectName.contains("\\")
                || projectName.equals(".") || projectName.equals("..")) {
            System.err.println("Error: Invalid project name '" + projectName + "'.");
            return 2;
        }

        String sanitizedArtifact = projectName.toLowerCase().replaceAll("[^a-z0-9-]", "-");
        String sanitizedPackageSuffix = sanitizedArtifact.replace("-", "");
        if (sanitizedPackageSuffix.isEmpty()) {
            sanitizedPackageSuffix = "app";
        }
        String basePackage = projectOptions.groupId + "." + sanitizedPackageSuffix;

        ProjectConfig config = new ProjectConfig(
                projectName,
                projectOptions.groupId,
                sanitizedArtifact,
                basePackage,
                projectOptions.javaVersion,
                projectOptions.springBootVersion,
                projectOptions.outputDir.toAbsolutePath().normalize().resolve(projectName),
                dependencyOptions.dependencies,
                dependencyOptions.minimal,
                featureOptions.mysql,
                featureOptions.jwt,
                featureOptions.docker,
                featureOptions.swagger,
                featureOptions.ci
        );

        try {
            ProjectGenerator generator = new ProjectGenerator();
            generator.generate(config);
            System.out.println("Successfully generated project at: " + config.outputDirectory());
            return 0;
        } catch (Exception e) {
            log.error("Failed to generate project '{}': {}", projectName, e.getMessage(), e);
            System.err.println("Error: " + e.getMessage());
            return 1;
        }
    }
}
