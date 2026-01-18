package com.priorityqueue.config;

import java.io.IOException;
import java.nio.file.Path;

public interface ConfigCodec<T> {
    T defaultValue();

    T decode(Path path) throws IOException;

    void encode(Path path, T value) throws IOException;
}
