package com.spring_gen.cli.core;

import com.spring_gen.cli.model.ProjectConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Orchestrates end-to-end Spring Boot project generation:
 * 1. Fetch base project from Spring Initializr
 * 2. Apply base and feature FreeMarker templates
 * 3. Safely merge YAML configurations
 */
public class ProjectGenerator {

    private static final Logger log = LoggerFactory.getLogger(ProjectGenerator.class);

    private final SpringInitializrClient initializrClient;
    private final TemplateManager templateManager;
    private final YamlMerger yamlMerger;
    private final PomMerger pomMerger;

    public ProjectGenerator() {
        this(new SpringInitializrClient(), new TemplateManager(), new YamlMerger(), new PomMerger());
    }

    public ProjectGenerator(
            SpringInitializrClient initializrClient,
            TemplateManager templateManager,
            YamlMerger yamlMerger,
            PomMerger pomMerger
    ) {
        this.initializrClient = initializrClient;
        this.templateManager = templateManager;
        this.yamlMerger = yamlMerger;
        this.pomMerger = pomMerger;
    }

    public void generate(ProjectConfig config) throws IOException, InterruptedException {
        Path projectRoot = config.outputDirectory();
        if (Files.exists(projectRoot)) {
            throw new IOException("Target directory already exists: " + projectRoot);
        }

        log.info("Generating project '{}' in {}", config.projectName(), projectRoot);
        initializrClient.fetchAndExtract(config, projectRoot);

        Map<String, Object> model = config.toTemplateModel();
        Path javaSourceRoot = projectRoot.resolve("src/main/java").resolve(config.basePackagePath());
        Path resourcesRoot = projectRoot.resolve("src/main/resources");
        Path appYaml = resourcesRoot.resolve("application.yml");

        // Always render base README
        templateManager.renderToFile("base/README.md.ftl", model, projectRoot.resolve("README.md"));

        if (config.mysql()) {
            log.info("Applying MySQL + Flyway templates...");
            String mysqlYaml = templateManager.renderToString("mysql/application-mysql.yml.ftl", model);
            yamlMerger.mergeIntoFile(appYaml, mysqlYaml);
        }

        if (config.jwt()) {
            log.info("Applying JWT Security templates...");
            templateManager.renderToFile(
                    "jwt/SecurityConfig.java.ftl",
                    model,
                    javaSourceRoot.resolve("config/SecurityConfig.java")
            );
        }

        if (config.swagger()) {
            log.info("Applying OpenAPI / Swagger templates...");
            pomMerger.addDependencyIfMissing(
                    projectRoot.resolve("pom.xml"),
                    "org.springdoc",
                    "springdoc-openapi-starter-webmvc-ui",
                    "3.2.0"
            );
            templateManager.renderToFile(
                    "swagger/OpenApiConfig.java.ftl",
                    model,
                    javaSourceRoot.resolve("config/OpenApiConfig.java")
            );
        }

        if (config.docker()) {
            log.info("Applying Docker templates...");
            templateManager.renderToFile("docker/Dockerfile.ftl", model, projectRoot.resolve("Dockerfile"));
            templateManager.renderToFile("docker/docker-compose.yml.ftl", model, projectRoot.resolve("docker-compose.yml"));
        }

        if (config.ci()) {
            log.info("Applying GitHub Actions CI workflow...");
            templateManager.renderToFile(
                    "ci/ci.yml.ftl",
                    model,
                    projectRoot.resolve(".github/workflows/ci.yml")
            );
        }
    }
}
