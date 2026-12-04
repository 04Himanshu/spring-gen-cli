package com.spring_gen.cli.model;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable configuration representing the user's CLI options for generating a Spring Boot project.
 */
public record ProjectConfig(
        String projectName,
        String groupId,
        String artifactId,
        String basePackage,
        String javaVersion,
        String springBootVersion,
        Path outputDirectory,
        List<String> dependencies,
        boolean minimal,
        boolean mysql,
        boolean jwt,
        boolean docker,
        boolean swagger,
        boolean ci
) {
    /**
     * Converts this configuration into a FreeMarker-compatible data model map.
     */
    public Map<String, Object> toTemplateModel() {
        Map<String, Object> model = new HashMap<>();
        model.put("projectName", projectName);
        model.put("groupId", groupId);
        model.put("artifactId", artifactId);
        model.put("basePackage", basePackage);
        model.put("javaVersion", javaVersion);
        model.put("springBootVersion", springBootVersion);
        model.put("dependencies", dependencies);
        model.put("minimal", minimal);
        model.put("mysql", mysql);
        model.put("jwt", jwt);
        model.put("docker", docker);
        model.put("swagger", swagger);
        model.put("ci", ci);
        return model;
    }

    /**
     * Returns the package path (e.g. "com/devata/myapp") for placing Java source files.
     */
    public String basePackagePath() {
        return basePackage.replace('.', '/');
    }
}
