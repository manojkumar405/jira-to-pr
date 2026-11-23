package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class AnthropicProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicProvider.class);
    private final JiraToPrProperties properties;

    public AnthropicProvider(JiraToPrProperties properties) {
        this.properties = properties;
    }

    @Override
    public String chat(String prompt) {
        log.info("Calling Anthropic with prompt: {}", prompt.substring(0, Math.min(100, prompt.length())));
        // TODO: Implement actual Anthropic API call
        return "Anthropic response for: " + prompt;
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        log.info("Calling Anthropic with system prompt");
        // TODO: Implement actual Anthropic API call
        return "Anthropic response with system prompt";
    }

    @Override
    public String chat(List<Map<String, String>> messages) {
        log.info("Calling Anthropic with {} messages", messages.size());
        // TODO: Implement actual Anthropic API call
        return "Anthropic response for multi-message chat";
    }

    @Override
    public String getProviderName() {
        return "anthropic";
    }
}
