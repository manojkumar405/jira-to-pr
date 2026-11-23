package dev.manoj.jirato.pr.cli.command;

import dev.manoj.jirato.pr.cli.RestClient;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * View the generated plan in HTML format.
 *
 * Usage: jira-to-pr plan --id <workflow-id>
 */
@Command(
    name = "plan",
    description = "View the generated plan in HTML format"
)
public class PlanCommand implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Backend server URL (default: http://localhost:8080)", defaultValue = "http://localhost:8080")
    private String serverUrl;

    @Option(names = {"-i", "--id"}, required = true, description = "Workflow ID (UUID)")
    private String workflowId;

    @Option(names = {"-o", "--output"}, description = "Save plan to file instead of opening in browser")
    private String outputFile;

    @Option(names = {"-b", "--browser"}, description = "Open plan in default browser")
    private boolean openBrowser;

    @Override
    public Integer call() {
        RestClient client = new RestClient(serverUrl);

        String planFile = outputFile != null ? outputFile : "plan_" + workflowId + ".html";

        System.out.println("Fetching plan for workflow: " + workflowId);

        try {
            client.getToFile("/api/workflows/" + workflowId + "/plan", planFile);
            System.out.println("Plan saved to: " + planFile);

            if (openBrowser || outputFile == null) {
                openInBrowser(planFile);
            }

            return 0;
        } catch (Exception e) {
            System.err.println("Error fetching plan: " + e.getMessage());
            return 1;
        }
    }

    private void openInBrowser(String filePath) {
        try {
            Path path = Path.of(filePath).toAbsolutePath();
            String os = System.getProperty("os.name").toLowerCase();

            if (os.contains("mac") || os.contains("darwin")) {
                Runtime.getRuntime().exec(new String[]{"open", path.toString()});
                System.out.println("Opening plan in default browser...");
            } else if (os.contains("win")) {
                Runtime.getRuntime().exec(new String[]{"rundll32", "url.dll,FileProtocolHandler", path.toString()});
                System.out.println("Opening plan in default browser...");
            } else {
                Runtime.getRuntime().exec(new String[]{"xdg-open", path.toString()});
                System.out.println("Opening plan in default browser...");
            }
        } catch (IOException e) {
            System.err.println("Could not open browser: " + e.getMessage());
            System.err.println("Open the file manually: " + filePath);
        }
    }
}
