package dev.manoj.jirato.pr.platform;

import dev.manoj.jirato.pr.model.PlatformType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PlatformAdapterFactory {

    private final Map<PlatformType, PlatformAdapter> adapters;

    public PlatformAdapterFactory(List<PlatformAdapter> adapterList) {
        this.adapters = new ConcurrentHashMap<>();
        for (PlatformAdapter adapter : adapterList) {
            adapters.put(adapter.getPlatformType(), adapter);
        }
    }

    public PlatformAdapter getAdapter(PlatformType platformType) {
        PlatformAdapter adapter = adapters.get(platformType);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for platform: " + platformType);
        }
        return adapter;
    }

    public PlatformAdapter getAdapter(String platformName) {
        PlatformType type = PlatformType.valueOf(platformName.toUpperCase());
        return getAdapter(type);
    }
}
