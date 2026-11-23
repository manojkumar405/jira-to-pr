package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * List all workflows.
 *
 * Usage: jira-to-pr list
 */
@Command(
    name = "list",
    description = "List all workflows"
)
public class ListCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-r", "--raw"}, description = "Output raw JSON instead of formatted table")
    private boolean raw;

    @Override
    public Integer call() {
        RestClient client = new RestClient(serverUrl);

        String response = client.get("/api/workflows");

        if (raw) {
            System.out.println(response);
        } else {
            printWorkflowTable(response);
        }

        return 0;
    }

    private void printWorkflowTable(String json) {
        // Simple table format for workflow list
        System.out.println();
        System.out.println("WORKFLOWS");
        System.out.println("─────────────────────────────────────────────────────────────────");
        System.out.printf("%-38s %-15s %-18s%n", "ID", "TICKET", "STATUS");
        System.out.println("─────────────────────────────────────────────────────────────────");

        // Parse array items by finding each "id" field
        int index = 0;
        while (true) {
            int idStart = json.indexOf("\"id\"", index);
            if (idStart == -1) break;

            String id = extractValue(json, idStart);
            int ticketStart = json.indexOf("\"jiraTicketId\"", index);
            String ticket = ticketStart > idStart && ticketStart < json.indexOf("\"id\"", idStart + 1) + 100
                ? extractValue(json, ticketStart) : "?";
            int statusStart = json.indexOf("\"status\"", index);
            String status = statusStart > idStart && statusStart < json.indexOf("\"id\"", idStart + 1) + 200
                ? extractValue(json, statusStart) : "?";

            System.out.printf("%-38s %-15s %-18s%n", truncate(id, 38), truncate(ticket, 15), truncate(status, 18));
            index = idStart + 1;
        }

        System.out.println("─────────────────────────────────────────────────────────────────");
    }

    private String extractValue(String json, int keyStart) {
        int colon = json.indexOf(":", keyStart);
        int quoteStart = json.indexOf("\"", colon);
        int quoteEnd = json.indexOf("\"", quoteStart + 1);
        if (quoteStart == -1 || quoteEnd == -1) return "?";
        return json.substring(quoteStart + 1, quoteEnd);
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() > maxLen ? s.substring(0, maxLen - 3) + "..." : s;
    }
}
