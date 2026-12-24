package com.agriconnect.support;

import com.agriconnect.shared.domain.CodeSequence;
import java.util.HashMap;
import java.util.Map;

public class InMemoryCodeSequence implements CodeSequence {

    private final Map<String, Long> next = new HashMap<>();

    @Override
    public synchronized long next(String series) {
        long value = next.getOrDefault(series, 1L);
        next.put(series, value + 1);
        return value;
    }
}
