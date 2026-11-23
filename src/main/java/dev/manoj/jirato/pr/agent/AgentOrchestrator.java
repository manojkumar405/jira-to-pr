package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AgentOrchestrator {

    private final Map<String, AiProvider> providers;
    private final JiraToPrProperties properties;

    public AgentOrchestrator(List<AiProvider> providerList, JiraToPrProperties properties) {
        this.providers = new ConcurrentHashMap<>();
        this.properties = properties;
        for (AiProvider provider : providerList) {
            providers.put(provider.getProviderName(), provider);
        }
    }

    public AiProvider getProvider() {
        String providerName = properties.getAi().getProvider();
        AiProvider provider = providers.get(providerName);
        if (provider == null) {
            throw new IllegalArgumentException("AI provider not found: " + providerName);
        }
        return provider;
    }

    public String chat(String prompt) {
        return getProvider().chat(prompt);
    }

    public String chat(String systemPrompt, String userPrompt) {
        return getProvider().chat(systemPrompt, userPrompt);
    }
}
