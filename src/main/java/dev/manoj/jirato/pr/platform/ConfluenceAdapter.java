package dev.manoj.jirato.pr.platform;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.model.PlatformType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Component
public class ConfluenceAdapter implements PlatformAdapter {

    private static final Logger log = LoggerFactory.getLogger(ConfluenceAdapter.class);

    private final RestTemplate restTemplate;
    private final JiraToPrProperties properties;

    public ConfluenceAdapter(RestTemplate restTemplate, JiraToPrProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.CONFLUENCE;
    }

    @Override
    public List<Map<String, Object>> searchKnowledgeBase(String query) {
        log.info("Searching Confluence for: {}", query);
        JiraToPrProperties.Platform config = properties.getPlatforms().get("confluence");
        if (config == null || config.getUrl() == null) {
            log.warn("Confluence configuration not found");
            return Collections.emptyList();
        }

        try {
            String url = config.getUrl() + "/rest/api/content?limit=10&expand=body.storage,version";
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                    (config.getUsername() + ":" + config.getToken()).getBytes()));
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            if (response.getBody() != null && response.getBody().containsKey("results")) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> results = (List<Map<String, Object>>) response.getBody().get("results");
                return results != null ? results : Collections.emptyList();
            }
        } catch (Exception e) {
            log.error("Failed to search Confluence: {}", e.getMessage());
        }
        return Collections.emptyList();
    }
}
