package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * Cancel a workflow.
 *
 * Usage: jira-to-pr cancel --id <workflow-id>
 */
@Command(
    name = "cancel",
    description = "Cancel a workflow"
)
public class CancelCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-i", "--id"}, required = true, description = "Workflow ID (UUID)")
    private String workflowId;

    @Override
    public Integer call() {
        RestClient client = new RestClient(serverUrl);

        System.out.println("Cancelling workflow: " + workflowId);

        try {
            client.post("/api/workflows/" + workflowId + "/cancel");
            System.out.println("✓ Workflow cancelled.");
            return 0;
        } catch (Exception e) {
            System.err.println("✗ Failed to cancel workflow: " + e.getMessage());
            return 1;
        }
    }
}
