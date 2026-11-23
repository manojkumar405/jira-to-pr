package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * Start a new workflow for a Jira ticket.
 *
 * Usage: jira-to-pr start --ticket PROJ-123 --platform GITHUB
 */
@Command(
    name = "start",
    description = "Start a new workflow for a Jira ticket"
)
public class StartCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-t", "--ticket"}, required = true, description = "Jira ticket ID (e.g., PROJ-123)")
    private String ticketId;

    @Option(names = {"-p", "--platform"}, description = "Platform type: GITHUB, GITLAB, BITBUCKET (default: GITHUB)", defaultValue = "GITHUB")
    private String platform;

    @Option(names = {"-w", "--watch"}, description = "Watch workflow progress until completion")
    private boolean watch;

    @Override
    public Integer call() {
        RestClient client = new RestClient(serverUrl);

        // Build JSON body manually to avoid dependency on JSON library
        String jsonBody = String.format(
            "{\"jiraTicketId\":\"%s\",\"platform\":\"%s\"}",
            ticketId, platform.toUpperCase()
        );

        System.out.println("Starting workflow for ticket: " + ticketId);
        System.out.println("Platform: " + platform.toUpperCase());
        System.out.println();

        String response = client.post("/api/workflows", jsonBody);
        System.out.println("Workflow started!");
        System.out.println(response);

        if (watch) {
            // Extract workflow ID from response (simple parsing)
            String workflowId = extractId(response);
            if (workflowId != null) {
                System.out.println();
                System.out.println("Watching workflow progress...");
                WatchCommand.watch(workflowId, serverUrl);
            }
        }

        return 0;
    }

    private String extractId(String json) {
        // Simple extraction of "id" field from JSON
        int start = json.indexOf("\"id\"");
        if (start == -1) return null;
        int colon = json.indexOf(":", start);
        int quoteStart = json.indexOf("\"", colon);
        int quoteEnd = json.indexOf("\"", quoteStart + 1);
        if (quoteStart == -1 || quoteEnd == -1) return null;
        return json.substring(quoteStart + 1, quoteEnd);
    }
}
