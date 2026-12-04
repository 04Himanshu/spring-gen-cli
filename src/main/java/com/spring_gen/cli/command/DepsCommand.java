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
        description = "List or search valid Spring Initializr dependency IDs."
)
public class DepsCommand implements Callable<Integer> {

    @Parameters(index = "0", arity = "0..1", description = "Optional keyword to filter dependencies (e.g. postgres, security, kafka).")
    private String keyword;

    @Override
    public Integer call() {
        try {
            InitializrMetadataClient client = new InitializrMetadataClient();
            List<DependencyInfo> results = client.search(keyword);
            if (results.isEmpty()) {
                System.out.println("No dependencies found matching '" + keyword + "'.");
                return 0;
            }
            for (DependencyInfo info : results) {
                System.out.printf("%-24s %s — %s%n", info.id(), info.name(), info.description());
            }
            return 0;
        } catch (Exception e) {
            System.err.println("Failed to fetch dependencies: " + e.getMessage());
            return 1;
        }
    }
}
