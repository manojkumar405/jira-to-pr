package dev.manoj.jirato.pr.customization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.LoaderOptions;

import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Fetches project customization from remote sources:
 * - HTTP/HTTPS endpoints returning YAML
 * - Confluence pages (via REST API)
 * - Git repositories (raw file URLs)
 *
 * Supports authentication via headers configured in application.yml.
 */
@Service
public class RemoteConfigService {

    private static final Logger log = LoggerFactory.getLogger(RemoteConfigService.class);

    private final HttpClient httpClient;

    public RemoteConfigService() {
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    }

    /**
     * Fetch customization from a remote URL.
     *
     * @param url the URL to fetch YAML config from
     * @return ProjectCustomization or empty if fetch fails
     */
    public ProjectCustomization fetchFromUrl(String url) {
        if (url == null || url.isBlank()) {
            log.warn("No remote config URL provided");
            return new ProjectCustomization();
        }

        try {
            log.info("Fetching remote customization from: {}", url);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "text/yaml, text/plain, application/yaml, */*")
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String body = response.body();
                if (body == null || body.isBlank()) {
                    log.warn("Empty response from remote config URL: {}", url);
                    return new ProjectCustomization();
                }
                return parseYaml(body);
            } else {
                log.warn("Failed to fetch remote config from {}: HTTP {}", url, response.statusCode());
                return new ProjectCustomization();
            }
        } catch (Exception e) {
            log.error("Failed to fetch remote config from {}: {}", url, e.getMessage());
            return new ProjectCustomization();
        }
    }

    /**
     * Fetch customization from a Confluence page.
     * Uses the Confluence REST API to get page body storage format, then extracts YAML.
     *
     * @param confluenceUrl base Confluence URL (e.g., https://company.atlassian.net/wiki)
     * @param pageId the Confluence page ID
     * @param apiKey API token for authentication
     * @return ProjectCustomization or empty if fetch fails
     */
    public ProjectCustomization fetchFromConfluence(String confluenceUrl, String pageId, String apiKey) {
        if (confluenceUrl == null || pageId == null) {
            log.warn("Confluence URL and page ID are required");
            return new ProjectCustomization();
        }

        String apiUrl = confluenceUrl.replace("/wiki", "") + "/wiki/rest/api/content/" + pageId
            + "?expand=body.storage";

        try {
            log.info("Fetching customization from Confluence page: {}", pageId);

            String auth = "x-token:" + apiKey;
            String authHeader = java.util.Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .header("Authorization", "Basic " + authHeader)
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                // Extract YAML from Confluence JSON response
                String body = response.body();
                String yaml = extractYamlFromConfluenceJson(body);
                if (yaml != null && !yaml.isBlank()) {
                    return parseYaml(yaml);
                }
            }

            log.warn("Failed to fetch from Confluence page {}: HTTP {}", pageId, response.statusCode());
            return new ProjectCustomization();
        } catch (Exception e) {
            log.error("Failed to fetch from Confluence: {}", e.getMessage());
            return new ProjectCustomization();
        }
    }

    /**
     * Extract YAML content from Confluence JSON response.
     * Looks for YAML code blocks in the storage format body.
     */
    private String extractYamlFromConfluenceJson(String json) {
        try {
            // Simple extraction: look for YAML content in the body
            // Confluence stores content as HTML in body.storage.value
            int bodyStart = json.indexOf("\"value\":\"");
            if (bodyStart == -1) return null;

            bodyStart += 9; // Skip '"value":"'
            int bodyEnd = json.indexOf("\"", bodyStart);
            if (bodyEnd == -1) return null;

            String html = json.substring(bodyStart, bodyEnd);

            // Look for <ac:structured-macro ac:name="yaml"> or code blocks with yaml class
            int yamlStart = html.indexOf("<ac:parameter ac:name=\"body\">");
            if (yamlStart != -1) {
                yamlStart += 30;
                int yamlEnd = html.indexOf("</ac:parameter>", yamlStart);
                if (yamlEnd != -1) {
                    return html.substring(yamlStart, yamlEnd);
                }
            }

            // Fallback: look for <pre><code class="language-yaml">
            int preStart = html.indexOf("language-yaml");
            if (preStart != -1) {
                preStart = html.indexOf(">", preStart) + 1;
                int preEnd = html.indexOf("</code>", preStart);
                if (preEnd != -1) {
                    return html.substring(preStart, preEnd);
                }
            }

            return null;
        } catch (Exception e) {
            log.warn("Failed to extract YAML from Confluence JSON: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Parse YAML string into ProjectCustomization.
     */
    private ProjectCustomization parseYaml(String yamlContent) {
        try {
            LoaderOptions loaderOptions = new LoaderOptions();
            loaderOptions.setMaxAliasesForCollections(500);
            Yaml yaml = new Yaml(new Constructor(ProjectCustomization.class, loaderOptions));

            try (ByteArrayInputStream bais = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8))) {
                ProjectCustomization customization = yaml.load(bais);
                if (customization == null) {
                    log.warn("Empty YAML content parsed");
                    return new ProjectCustomization();
                }
                log.info("Parsed remote customization for project: {}",
                    customization.getProjectName() != null ? customization.getProjectName() : "unnamed");
                return customization;
            }
        } catch (Exception e) {
            log.error("Failed to parse YAML: {}", e.getMessage());
            return new ProjectCustomization();
        }
    }
}
