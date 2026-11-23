package dev.manoj.jirato.pr.cli;

import dev.manoj.jirato.pr.cli.command.*;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.net.URI;

/**
 * Main CLI entry point for the Jira-to-PR Agent Framework.
 *
 * Usage:
 *   jira-to-pr start --ticket PROJ-123 --platform GITHUB
 *   jira-to-pr status --id <workflow-id>
 *   jira-to-pr list
 *   jira-to-pr plan --id <workflow-id>
 *   jira-to-pr approve --id <workflow-id>
 *   jira-to-pr cancel --id <workflow-id>
 */
@Command(
    name = "jira-to-pr",
    mixinStandardHelpOptions = true,
    version = "jira-to-pr-cli 0.0.1-SNAPSHOT",
    description = "CLI tool for the Jira-to-PR Agent Orchestration Framework",
    subcommands = {
        StartCommand.class,
        StatusCommand.class,
        ListCommand.class,
        PlanCommand.class,
        ApproveCommand.class,
        CancelCommand.class,
        WatchCommand.class
    }
)
public class JiraToPrCli implements Runnable {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Override
    public void run() {
        // Show help when no subcommand is provided
        System.out.println("Jira-to-PR Agent Orchestration Framework CLI");
        System.out.println();
        System.out.println("Usage: jira-to-pr [command] [options]");
        System.out.println();
        System.out.println("Available commands:");
        System.out.println("  start     Start a new workflow for a Jira ticket");
        System.out.println("  status    Check the status of a workflow");
        System.out.println("  list      List all workflows");
        System.out.println("  plan      View the generated plan in HTML");
        System.out.println("  approve   Approve a workflow to proceed");
        System.out.println("  cancel    Cancel a workflow");
        System.out.println("  watch     Watch workflow progress in real-time");
        System.out.println();
        System.out.println("Run 'jira-to-pr <command> --help' for more information on a command.");
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new JiraToPrCli()).execute(args);
        System.exit(exitCode);
    }
}
