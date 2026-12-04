package com.spring_gen.cli.command;

import com.spring_gen.cli.core.ProjectGenerator;
import com.spring_gen.cli.model.ProjectConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
        description = "Create a new production-ready Spring Boot application."
)
public class CreateCommand implements Callable<Integer> {

    private static final Logger log = LoggerFactory.getLogger(CreateCommand.class);

    @Parameters(index = "0", description = "Name of the project and target directory.")
    private String projectName;

    @Option(names = {"-g", "--group"}, defaultValue = "com.devata", description = "Maven groupId (default: ${DEFAULT-VALUE}).")
    private String groupId;

    @Option(names = {"-j", "--java"}, defaultValue = "25", description = "Java version (default: ${DEFAULT-VALUE}).")
    private String javaVersion;

    @Option(names = {"-b", "--boot"}, defaultValue = "4.0.0", description = "Spring Boot version (default: ${DEFAULT-VALUE}).")
    private String springBootVersion;

    @Option(names = {"-o", "--output"}, defaultValue = ".", description = "Parent directory to generate the project in (default: current directory).")
    private Path outputDir;

    @Option(
            names = {"-d", "--deps", "--dependencies"},
            split = ",",
            description = "Comma-separated Spring Initializr dependency IDs (e.g. web,data-jpa,postgresql,lombok)."
    )
    private List<String> dependencies = List.of();

    @Option(
            names = "--minimal",
            description = "Skip default dependencies (web, actuator, validation) and use only specified dependencies/flags."
    )
    private boolean minimal;

    @Option(names = "--mysql", description = "Include MySQL, Spring Data JPA, and Flyway migrations.")
    private boolean mysql;

    @Option(names = "--jwt", description = "Include Spring Security with stateless JWT authentication.")
    private boolean jwt;

    @Option(names = "--docker", description = "Include multi-stage Dockerfile and docker-compose.yml.")
    private boolean docker;

    @Option(names = "--swagger", description = "Include OpenAPI / Swagger UI configuration.")
    private boolean swagger;

    @Option(names = "--ci", description = "Include GitHub Actions CI workflow.")
    private boolean ci;

    @Override
    public Integer call() {
        String sanitizedArtifact = projectName.toLowerCase().replaceAll("[^a-z0-9-]", "-");
        String sanitizedPackageSuffix = sanitizedArtifact.replace("-", "");
        String basePackage = groupId + "." + sanitizedPackageSuffix;

        ProjectConfig config = new ProjectConfig(
                projectName,
                groupId,
                sanitizedArtifact,
                basePackage,
                javaVersion,
                springBootVersion,
                outputDir.toAbsolutePath().normalize().resolve(projectName),
                dependencies,
                minimal,
                mysql,
                jwt,
                docker,
                swagger,
                ci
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
