package com.spring_gen.cli;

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
        version = "spring-gen 0.1.0",
        description = "Generate production-ready Spring Boot applications with enterprise defaults.",
        subcommands = {
                CreateCommand.class,
                DepsCommand.class,
                InstallCommand.class,
                TemplateCommand.class,
                UpgradeCommand.class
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
