package com.spring_gen.cli.command;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

/**
 * Subcommand: {@code spring-gen template <list|install|update>}
 * Placeholder for Phase 2 Central Template Registry integration.
 */
@Command(
        name = "template",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        usageHelpAutoWidth = true,
        description = "Discover, install, and update templates from the central registry.",
        commandListHeading = "%nCommands:%n",
        subcommands = {
                TemplateCommand.ListCmd.class,
                TemplateCommand.InstallCmd.class,
                TemplateCommand.UpdateCmd.class
        }
)
public class TemplateCommand implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    @Command(name = "list", aliases = "ls", mixinStandardHelpOptions = true, usageHelpAutoWidth = true, description = "List available templates (built-in and registry).")
    static class ListCmd implements Runnable {
        @Override
        public void run() {
            System.out.println("Built-in templates:");
            System.out.println("  - base     (Spring Boot 4 + Java 25 skeleton)");
            System.out.println("  - mysql    (MySQL + Spring Data JPA + Flyway)");
            System.out.println("  - jwt      (Spring Security + JWT RBAC)");
            System.out.println("  - docker   (Multi-stage Dockerfile + docker-compose)");
            System.out.println("  - swagger  (Springdoc OpenAPI / Swagger UI)");
            System.out.println("  - ci       (GitHub Actions CI/CD)");
        }
    }

    @Command(name = "install", mixinStandardHelpOptions = true, usageHelpAutoWidth = true, description = "Install a template from the central registry (Phase 2).")
    static class InstallCmd implements Runnable {
        @Parameters(index = "0", paramLabel = "<name>", description = "Template name to install.")
        private String templateName;

        @Override
        public void run() {
            System.out.println("Registry integration is scheduled for Phase 2. Using built-in template: " + templateName);
        }
    }

    @Command(name = "update", mixinStandardHelpOptions = true, usageHelpAutoWidth = true, description = "Update locally cached templates from the central registry (Phase 2).")
    static class UpdateCmd implements Runnable {
        @Override
        public void run() {
            System.out.println("Registry integration is scheduled for Phase 2. Built-in templates are up to date.");
        }
    }
}
