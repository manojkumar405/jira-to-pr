package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * Check the status of a workflow.
 *
 * Usage: jira-to-pr status --id <workflow-id>
 */
@Command(
    name = "status",
    description = "Check the status of a workflow"
)
public class StatusCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-i", "--id"}, required = true, description = "Workflow ID (UUID)")
    private String workflowId;

    @Override
    public Integer call() {
        RestClient client = new RestClient(serverUrl);

        System.out.println("Fetching workflow status...");
        System.out.println();

        String response = client.get("/api/workflows/" + workflowId);
        printWorkflowStatus(response);

        return 0;
    }

    private void printWorkflowStatus(String json) {
        // Extract key fields for a nice display
        String id = extractJsonString(json, "id");
        String ticketId = extractJsonString(json, "jiraTicketId");
        String status = extractJsonString(json, "status");
        String platform = extractJsonString(json, "platformType");
        String createdAt = extractJsonString(json, "createdAt");

        System.out.println("Workflow: " + id);
        System.out.println("Ticket:   " + ticketId);
        System.out.println("Platform: " + platform);
        System.out.println("Status:   " + status);
        System.out.println("Created:  " + createdAt);

        // Color-code the status
        if (status != null) {
            System.out.println();
            switch (status) {
                case "COMPLETED":
                    System.out.println("✓ Workflow completed successfully!");
                    break;
                case "FAILED":
                    System.out.println("✗ Workflow failed. Check logs for details.");
                    break;
                case "CANCELLED":
                    System.out.println("⊘ Workflow was cancelled.");
                    break;
                case "WAITING_FOR_APPROVAL":
                    System.out.println("⏸ Waiting for human approval. Use 'approve' command to proceed.");
                    break;
                default:
                    System.out.println("⏳ Workflow is in progress: " + status);
                    break;
            }
        }
    }

    private String extractJsonString(String json, String key) {
        int start = json.indexOf("\"" + key + "\"");
        if (start == -1) return null;
        int colon = json.indexOf(":", start);
        int quoteStart = json.indexOf("\"", colon);
        int quoteEnd = json.indexOf("\"", quoteStart + 1);
        if (quoteStart == -1 || quoteEnd == -1) return null;
        return json.substring(quoteStart + 1, quoteEnd);
    }
}
