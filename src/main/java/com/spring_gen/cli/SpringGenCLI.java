package com.spring_gen.cli;

import com.spring_gen.cli.command.AddCommand;
import com.spring_gen.cli.command.CreateCommand;
import com.spring_gen.cli.command.DepsCommand;
import com.spring_gen.cli.command.InstallCommand;
import com.spring_gen.cli.command.TemplateCommand;
import com.spring_gen.cli.command.UpgradeCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

/**
 * Root CLI entrypoint for Spring-Gen.
 */
@Command(
        name = "spring-gen",
        mixinStandardHelpOptions = true,
        sortOptions = false,
        usageHelpAutoWidth = true,
        version = "spring-gen 0.1.0",
        description = "Generate production-ready Spring Boot applications with enterprise defaults.",
        commandListHeading = "%nCommands:%n",
        subcommands = {
                CreateCommand.class,
                AddCommand.class,
                DepsCommand.class,
                InstallCommand.class,
                TemplateCommand.class,
                UpgradeCommand.class
        },
        footer = {
                "",
                "Examples:",
                "  spring-gen create myapp --mysql --jwt --docker --swagger --ci",
                "  spring-gen create myapp -d data-jpa,postgresql,lombok",
                "  spring-gen add kafka,redis",
                "  spring-gen deps postgres",
                "",
                "Run 'spring-gen <command> --help' for more information on a command."
        }
)
public class SpringGenCLI implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
        System.out.println();
        System.out.println("Tip: Run 'java -jar spring-gen.jar install' to install 'spring-gen' globally.");
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new SpringGenCLI()).execute(args);
        System.exit(exitCode);
    }
}
