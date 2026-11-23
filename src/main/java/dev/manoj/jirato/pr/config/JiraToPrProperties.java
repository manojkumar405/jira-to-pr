package dev.manoj.jirato.pr.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "jira-to-pr")
public class JiraToPrProperties {

    private Workflow workflow = new Workflow();
    private Ai ai = new Ai();
    private Map<String, Platform> platforms = new HashMap<>();

    public Workflow getWorkflow() {
        return workflow;
    }

    public void setWorkflow(Workflow workflow) {
        this.workflow = workflow;
    }

    public Ai getAi() {
        return ai;
    }

    public void setAi(Ai ai) {
        this.ai = ai;
    }

    public Map<String, Platform> getPlatforms() {
        return platforms;
    }

    public void setPlatforms(Map<String, Platform> platforms) {
        this.platforms = platforms;
    }

    public static class Workflow {
        private int maxReviewIterations = 5;
        private int confidenceThreshold = 80;
        private int timeoutMinutes = 120;

        public int getMaxReviewIterations() {
            return maxReviewIterations;
        }

        public void setMaxReviewIterations(int maxReviewIterations) {
            this.maxReviewIterations = maxReviewIterations;
        }

        public int getConfidenceThreshold() {
            return confidenceThreshold;
        }

        public void setConfidenceThreshold(int confidenceThreshold) {
            this.confidenceThreshold = confidenceThreshold;
        }

        public int getTimeoutMinutes() {
            return timeoutMinutes;
        }

        public void setTimeoutMinutes(int timeoutMinutes) {
            this.timeoutMinutes = timeoutMinutes;
        }
    }

    public static class Ai {
        private String provider = "openai";
        private String model = "gpt-4";
        private String apiKey;
        private int maxTokens = 4096;
        private double temperature = 0.7;

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public int getMaxTokens() {
            return maxTokens;
        }

        public void setMaxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
        }

        public double getTemperature() {
            return temperature;
        }

        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }
    }

    public static class Platform {
        private String url;
        private String username;
        private String token;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }
    }
}
