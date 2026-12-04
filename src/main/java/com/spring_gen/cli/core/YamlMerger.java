package com.spring_gen.cli.core;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Deep-merges YAML configuration snippets into an existing {@code application.yml} file.
 */
public class YamlMerger {

    private final ObjectMapper yamlMapper;

    public YamlMerger() {
        YAMLFactory factory = YAMLFactory.builder()
                .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
                .build();
        this.yamlMapper = new ObjectMapper(factory);
    }

    /**
     * Deep-merges {@code yamlSnippet} into {@code targetYamlFile}. Creates the file if missing.
     */
    public void mergeIntoFile(Path targetYamlFile, String yamlSnippet) throws IOException {
        Map<String, Object> base = new LinkedHashMap<>();
        if (Files.exists(targetYamlFile) && Files.size(targetYamlFile) > 0) {
            base = yamlMapper.readValue(targetYamlFile.toFile(), new TypeReference<>() {});
        }

        Map<String, Object> overlay = yamlMapper.readValue(yamlSnippet, new TypeReference<>() {});
        deepMerge(base, overlay);

        Files.createDirectories(targetYamlFile.getParent());
        yamlMapper.writeValue(targetYamlFile.toFile(), base);
    }

    @SuppressWarnings("unchecked")
    private void deepMerge(Map<String, Object> target, Map<String, Object> source) {
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            Object existing = target.get(key);

            if (existing instanceof Map<?, ?> existingMap && value instanceof Map<?, ?> sourceMap) {
                deepMerge((Map<String, Object>) existingMap, (Map<String, Object>) sourceMap);
            } else {
                target.put(key, value);
            }
        }
    }
}
