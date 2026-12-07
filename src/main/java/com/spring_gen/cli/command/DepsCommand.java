package com.spring_gen.cli.command;

import com.spring_gen.cli.core.InitializrMetadataClient;
import com.spring_gen.cli.core.InitializrMetadataClient.DependencyInfo;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.List;
import java.util.concurrent.Callable;

/**
 * Subcommand: {@code spring-gen deps [keyword]}
 * Lists or searches valid Spring Initializr dependency IDs.
 */
@Command(
        name = "deps",
        mixinStandardHelpOptions = true,
        usageHelpAutoWidth = true,
        description = "List or search valid Spring Initializr dependency IDs.",
        footer = {
                "",
                "Examples:",
                "  spring-gen deps",
                "  spring-gen deps postgres",
                "  spring-gen deps security"
        }
)
public class DepsCommand implements Callable<Integer> {

    @Parameters(index = "0", arity = "0..1", description = "Optional keyword to filter dependencies (e.g. postgres, security, kafka).")
    private String keyword;

    @Override
    public Integer call() {
        return printDependencies(keyword);
    }

    /**
     * Fetches and prints available Spring Initializr dependency IDs, optionally filtered by {@code keyword}.
     */
    public static int printDependencies(String keyword) {
        try {
            InitializrMetadataClient client = new InitializrMetadataClient();
            List<DependencyInfo> results = client.search(keyword);
            if (results.isEmpty()) {
                System.out.println("No dependencies found matching '" + keyword + "'.");
                return 0;
            }
            int idWidth = Math.max(24, results.stream().mapToInt(d -> d.id().length()).max().orElse(24)) + 4;
            String rowFormat = "%-" + idWidth + "s%s%n";
            System.out.printf(rowFormat, "ID", "DESCRIPTION");
            System.out.printf(rowFormat, "--", "-----------");
            for (DependencyInfo info : results) {
                System.out.printf(rowFormat, info.id(), info.description());
            }
            System.out.printf("%nTotal: %d dependencies%n", results.size());
            return 0;
        } catch (Exception e) {
            System.err.println("Failed to fetch dependencies: " + e.getMessage());
            return 1;
        }
    }
}
