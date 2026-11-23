package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * Approve a workflow to proceed past a human approval gate.
 *
 * Usage: jira-to-pr approve --id <workflow-id>
 */
@Command(
    name = "approve",
    description = "Approve a workflow to proceed past a human approval gate"
)
public class ApproveCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-i", "--id"}, required = true, description = "Workflow ID (UUID)")
    private String workflowId;

    @Override
    public Integer call() {
        RestClient client = new RestClient(serverUrl);

        System.out.println("Approving workflow: " + workflowId);

        try {
            client.post("/api/workflows/" + workflowId + "/approve");
            System.out.println("✓ Workflow approved! The agent will continue execution.");
            return 0;
        } catch (Exception e) {
            System.err.println("✗ Failed to approve workflow: " + e.getMessage());
            return 1;
        }
    }
}
