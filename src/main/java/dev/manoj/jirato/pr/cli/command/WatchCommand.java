package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * Watch a workflow's progress in real-time.
 *
 * Usage: jira-to-pr watch --id <workflow-id>
 */
@Command(
    name = "watch",
    description = "Watch a workflow's progress in real-time"
)
public class WatchCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-i", "--id"}, required = true, description = "Workflow ID (UUID)")
    private String workflowId;

    @Option(names = {"-d", "--delay"}, description = "Polling delay in seconds (default: 5)", defaultValue = "5")
    private int delaySeconds;

    @Override
    public Integer call() {
        return watch(workflowId, serverUrl, delaySeconds);
    }

    static int watch(String workflowId, String serverUrl) {
        return watch(workflowId, serverUrl, 5);
    }

    static int watch(String workflowId, String serverUrl, int delaySeconds) {
        RestClient client = new RestClient(serverUrl);

        String[] terminalStates = {"COMPLETED", "FAILED", "CANCELLED"};
        String status = null;

        System.out.println("Watching workflow: " + workflowId);
        System.out.println("Press Ctrl+C to stop watching.");
        System.out.println();

        try {
            while (true) {
                String response = client.get("/api/workflows/" + workflowId);
                status = extractJsonStatic(response, "status");

                if (status == null) {
                    System.err.println("Could not parse status from response.");
                    return 1;
                }

                // Clear line and print status
                System.out.print("\r  Status: " + status);

                // Check for terminal states
                boolean isTerminal = false;
                for (String terminal : terminalStates) {
                    if (terminal.equals(status)) {
                        isTerminal = true;
                        break;
                    }
                }

                if (isTerminal) {
                    System.out.println(); // New line after status
                    System.out.println();
                    switch (status) {
                        case "COMPLETED":
                            System.out.println("✓ Workflow completed successfully!");
                            String prUrl = extractJsonStatic(response, "prUrl");
                            if (prUrl != null && !prUrl.isEmpty()) {
                                System.out.println("  PR URL: " + prUrl);
                            }
                            return 0;
                        case "FAILED":
                            System.out.println("✗ Workflow failed.");
                            return 1;
                        case "CANCELLED":
                            System.out.println("⊘ Workflow was cancelled.");
                            return 1;
                    }
                }

                // Check for approval needed
                if ("WAITING_FOR_APPROVAL".equals(status)) {
                    System.out.println(" → Waiting for human approval");
                    System.out.println("  Run: jira-to-pr approve --id " + workflowId);
                    System.out.println("  Run: jira-to-pr cancel --id " + workflowId);
                    System.out.println();
                    System.out.println("Waiting for approval...");
                }

                Thread.sleep(delaySeconds * 1000L);
            }
        } catch (InterruptedException e) {
            System.out.println();
            System.out.println("Watching stopped.");
            return 130; // Standard exit code for Ctrl+C
        } catch (Exception e) {
            System.err.println("Error watching workflow: " + e.getMessage());
            return 1;
        }
    }

    private static String extractJsonStatic(String json, String key) {
        int start = json.indexOf("\"" + key + "\"");
        if (start == -1) return null;
        int colon = json.indexOf(":", start);
        int quoteStart = json.indexOf("\"", colon);
        int quoteEnd = json.indexOf("\"", quoteStart + 1);
        if (quoteStart == -1 || quoteEnd == -1) return null;
        return json.substring(quoteStart + 1, quoteEnd);
    }
}
