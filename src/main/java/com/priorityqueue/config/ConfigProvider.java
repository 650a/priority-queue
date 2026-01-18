package com.priorityqueue.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigProvider {
    private final Path configDir;

    public ConfigProvider(Path configDir) {
        this.configDir = configDir;
    }

    public <T> T withConfig(String name, ConfigCodec<T> codec) {
        try {
            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }
            Path path = configDir.resolve(name + ".json");
            if (!Files.exists(path)) {
                T defaultValue = codec.defaultValue();
                codec.encode(path, defaultValue);
                return defaultValue;
            }
            return codec.decode(path);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load config: " + name, e);
        }
    }
}
