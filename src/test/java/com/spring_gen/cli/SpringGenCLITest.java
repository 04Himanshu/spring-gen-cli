package com.spring_gen.cli;

import com.spring_gen.cli.command.InstallCommand;
import com.spring_gen.cli.core.InitializrMetadataClient;
import com.spring_gen.cli.core.PomMerger;
import com.spring_gen.cli.core.SpringInitializrClient;
import com.spring_gen.cli.core.TemplateManager;
import com.spring_gen.cli.core.YamlMerger;
import com.spring_gen.cli.model.ProjectConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpringGenCLITest {

    @Test
    void cliHelpExitsWithZero() {
        int exitCode = new CommandLine(new SpringGenCLI()).execute("--help");
        assertThat(exitCode).isZero();
    }

    @Test
    void buildsDependencyListFromFeatureFlags() {
        ProjectConfig config = new ProjectConfig(
                "MyApp",
                "com.devata",
                "myapp",
                "com.devata.myapp",
                "25",
                "4.0.0",
                Path.of("myapp"),
                List.of("lombok"),
                false,
                true,
                true,
                false,
                false,
                false
        );

        SpringInitializrClient client = new SpringInitializrClient();
        String deps = client.buildDependencyList(config);

        assertThat(deps).isEqualTo("web,actuator,validation,lombok,data-jpa,mysql,flyway,security");
    }

    @Test
    void buildsMinimalDependencyListWithCustomDependencies() {
        ProjectConfig config = new ProjectConfig(
                "MyApp",
                "com.devata",
                "myapp",
                "com.devata.myapp",
                "25",
                "4.0.0",
                Path.of("myapp"),
                List.of("web", "lombok", "kafka"),
                true,
                false,
                false,
                false,
                false,
                false
        );

        SpringInitializrClient client = new SpringInitializrClient();
        String deps = client.buildDependencyList(config);

        assertThat(deps).isEqualTo("web,lombok,kafka");
    }

    @Test
    void rendersSecurityConfigWithSwaggerWhenBothEnabled() throws Exception {
        ProjectConfig config = new ProjectConfig(
                "MyApp",
                "com.devata",
                "myapp",
                "com.devata.myapp",
                "25",
                "4.0.0",
                Path.of("myapp"),
                List.of(),
                false,
                true,
                true,
                true,
                true,
                true
        );

        TemplateManager manager = new TemplateManager();
        String rendered = manager.renderToString("jwt/SecurityConfig.java.ftl", config.toTemplateModel());

        assertThat(rendered)
                .contains("package com.devata.myapp.config;")
                .contains("/v3/api-docs/**");
    }

    @Test
    void yamlMergerDeepMergesWithoutOverwritingExistingKeys(@TempDir Path tempDir) throws Exception {
        Path appYaml = tempDir.resolve("application.yml");
        Files.writeString(appYaml, """
                spring:
                  application:
                    name: myapp
                """);

        YamlMerger merger = new YamlMerger();
        merger.mergeIntoFile(appYaml, """
                spring:
                  flyway:
                    enabled: true
                """);

        String result = Files.readString(appYaml);
        assertThat(result)
                .contains("name: \"myapp\"")
                .contains("flyway:")
                .contains("enabled: true");
    }

    @Test
    void pomMergerAddsDependencyOnlyOnce(@TempDir Path tempDir) throws Exception {
        Path pom = tempDir.resolve("pom.xml");
        Files.writeString(pom, """
                <project>
                    <dependencies>
                        <dependency>
                            <groupId>org.springframework.boot</groupId>
                            <artifactId>spring-boot-starter-web</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """);

        PomMerger merger = new PomMerger();
        merger.addDependencyIfMissing(pom, "org.springdoc", "springdoc-openapi-starter-webmvc-ui", "3.2.0");
        merger.addDependencyIfMissing(pom, "org.springdoc", "springdoc-openapi-starter-webmvc-ui", "3.2.0");

        String content = Files.readString(pom);
        assertThat(content).containsOnlyOnce("springdoc-openapi-starter-webmvc-ui");
    }

    @Test
    void metadataClientSearchesAndValidatesDependencies(@TempDir Path tempDir) throws Exception {
        Path cacheFile = tempDir.resolve("metadata.json");
        Files.writeString(cacheFile, """
                {
                  "dependencies": {
                    "values": [
                      {
                        "name": "Web",
                        "values": [
                          { "id": "web", "name": "Spring Web", "description": "Build web apps" },
                          { "id": "postgresql", "name": "PostgreSQL Driver", "description": "JDBC driver" }
                        ]
                      }
                    ]
                  }
                }
                """);

        InitializrMetadataClient client = new InitializrMetadataClient("http://localhost:0/unused", cacheFile);
        assertThat(client.search("post")).extracting(InitializrMetadataClient.DependencyInfo::id)
                .containsExactly("postgresql");

        client.validateDependencies(List.of("web", "postgresql"));

        assertThatThrownBy(() -> client.validateDependencies(List.of("postgres")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("postgresql");
    }

    @Test
    void installCommandCopiesJarAndCreatesLauncher(@TempDir Path tempDir) throws Exception {
        Path fakeJar = tempDir.resolve("spring-gen.jar");
        Files.writeString(fakeJar, "dummy-jar");

        Path installDir = tempDir.resolve("bin");
        new InstallCommand().installTo(fakeJar, installDir, false);

        assertThat(installDir.resolve("spring-gen.jar")).exists();
        boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
        Path expectedLauncher = installDir.resolve(isWindows ? "spring-gen.cmd" : "spring-gen");
        assertThat(expectedLauncher).exists();
    }

    @Test
    void addHelpExitsWithZero() {
        int exitCode = new CommandLine(new SpringGenCLI()).execute("add", "--help");
        assertThat(exitCode).isZero();
    }

    @Test
    void addWithoutArgumentsReturnsExitCodeTwo() {
        int exitCode = new CommandLine(new SpringGenCLI()).execute("add");
        assertThat(exitCode).isEqualTo(2);
    }

    @Test
    void addFailsWithExitCodeOneWhenPomMissing(@TempDir Path tempDir) {
        int exitCode = new CommandLine(new SpringGenCLI()).execute("add", "lombok", "--dir", tempDir.toString());
        assertThat(exitCode).isEqualTo(1);
    }

    @Test
    void createRejectsInvalidProjectName() {
        int exitCode = new CommandLine(new SpringGenCLI()).execute("create", "../escape");
        assertThat(exitCode).isEqualTo(2);
    }

    @Test
    void pomMergerParsesAndAddsDependenciesWithScopeAndOptional(@TempDir Path tempDir) throws Exception {
        Path pom = tempDir.resolve("pom.xml");
        Files.writeString(pom, """
                <project>
                    <parent>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-starter-parent</artifactId>
                        <version>4.0.0</version>
                    </parent>
                    <dependencies>
                        <dependency>
                            <groupId>org.springframework.boot</groupId>
                            <artifactId>spring-boot-starter-web</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """);

        String snippet = """
                <project>
                    <dependencies>
                        <dependency>
                            <groupId>org.springframework.boot</groupId>
                            <artifactId>spring-boot-starter-web</artifactId>
                        </dependency>
                        <dependency>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                            <optional>true</optional>
                        </dependency>
                        <dependency>
                            <groupId>org.postgresql</groupId>
                            <artifactId>postgresql</artifactId>
                            <scope>runtime</scope>
                        </dependency>
                    </dependencies>
                </project>
                """;

        PomMerger merger = new PomMerger();
        assertThat(merger.readSpringBootVersion(pom, "3.0.0")).isEqualTo("4.0.0");

        List<PomMerger.DependencyCoordinate> parsed = merger.parseDependencies(snippet);
        assertThat(parsed).hasSize(3);

        assertThat(merger.addDependencyIfMissing(pom, parsed.get(0))).isFalse();
        assertThat(merger.addDependencyIfMissing(pom, parsed.get(1))).isTrue();
        assertThat(merger.addDependencyIfMissing(pom, parsed.get(2))).isTrue();

        String updated = Files.readString(pom);
        assertThat(updated).contains("<artifactId>lombok</artifactId>");
        assertThat(updated).contains("<optional>true</optional>");
        assertThat(updated).contains("<artifactId>postgresql</artifactId>");
        assertThat(updated).contains("<scope>runtime</scope>");
        assertThat(updated).doesNotContain("\n\n");
    }
}
