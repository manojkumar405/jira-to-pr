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
public class JiraAdapter implements PlatformAdapter {

    private static final Logger log = LoggerFactory.getLogger(JiraAdapter.class);

    private final RestTemplate restTemplate;
    private final JiraToPrProperties properties;

    public JiraAdapter(RestTemplate restTemplate, JiraToPrProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.JIRA;
    }

    @Override
    public Map<String, Object> fetchTicket(String ticketId) {
        log.info("Fetching Jira ticket: {}", ticketId);
        JiraToPrProperties.Platform config = properties.getPlatforms().get("jira");
        if (config == null || config.getUrl() == null) {
            log.warn("Jira configuration not found");
            return Collections.emptyMap();
        }

        try {
            String url = config.getUrl() + "/rest/api/2/issue/" + ticketId;
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                    (config.getUsername() + ":" + config.getToken()).getBytes()));
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            return response.getBody() != null ? response.getBody() : Collections.emptyMap();
        } catch (Exception e) {
            log.error("Failed to fetch Jira ticket: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }
}
