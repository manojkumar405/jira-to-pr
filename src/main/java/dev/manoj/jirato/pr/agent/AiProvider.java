package dev.manoj.jirato.pr.agent;

import java.util.List;
import java.util.Map;

public interface AiProvider {

    String chat(String prompt);

    String chat(String systemPrompt, String userPrompt);

    String chat(List<Map<String, String>> messages);

    default void stream(String prompt, AiResponseCallback callback) {
        throw new UnsupportedOperationException("Streaming not supported by this provider");
    }

    default List<float[]> embed(List<String> texts) {
        throw new UnsupportedOperationException("Embedding not supported by this provider");
    }

    String getProviderName();

    interface AiResponseCallback {
        void onChunk(String chunk);
        void onComplete(String fullResponse);
        void onError(Exception e);
    }
}
