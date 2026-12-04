package com.spring_gen.cli.core;

import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Renders FreeMarker templates from {@code src/main/resources/templates}.
 */
public class TemplateManager {

    private final Configuration freemarkerConfig;

    public TemplateManager() {
        this.freemarkerConfig = new Configuration(Configuration.VERSION_2_3_34);
        this.freemarkerConfig.setClassForTemplateLoading(TemplateManager.class, "/templates");
        this.freemarkerConfig.setDefaultEncoding(StandardCharsets.UTF_8.name());
        this.freemarkerConfig.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        this.freemarkerConfig.setLogTemplateExceptions(false);
        this.freemarkerConfig.setWrapUncheckedExceptions(true);
    }

    /**
     * Renders a template to a string.
     */
    public String renderToString(String templatePath, Map<String, Object> model) throws IOException {
        Template template = freemarkerConfig.getTemplate(templatePath);
        try (StringWriter writer = new StringWriter()) {
            template.process(model, writer);
            return writer.toString();
        } catch (TemplateException e) {
            throw new IOException("Failed to render template " + templatePath + ": " + e.getMessage(), e);
        }
    }

    /**
     * Renders a template directly to {@code outputFile}, creating parent directories if needed.
     */
    public void renderToFile(String templatePath, Map<String, Object> model, Path outputFile) throws IOException {
        Files.createDirectories(outputFile.getParent());
        Template template = freemarkerConfig.getTemplate(templatePath);
        try (Writer writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            template.process(model, writer);
        } catch (TemplateException e) {
            throw new IOException("Failed to render template " + templatePath + " to " + outputFile + ": " + e.getMessage(), e);
        }
    }
}
