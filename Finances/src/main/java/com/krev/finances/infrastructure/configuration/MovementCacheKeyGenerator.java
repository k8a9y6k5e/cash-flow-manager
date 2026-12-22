package com.krev.finances.infrastructure.configuration;

import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.LocalDate;

@Component("movementCacheKeyGenerator")
public class MovementCacheKeyGenerator implements KeyGenerator {
    private final MovementCacheVersion cacheVersion;

    public MovementCacheKeyGenerator(MovementCacheVersion cacheVersion) {
        this.cacheVersion = cacheVersion;
    }

    @Override
    public Object generate(Object target, Method method, Object... parameters) {
        if (parameters.length != 3
                || !(parameters[0] instanceof LocalDate initialDate)
                || !(parameters[1] instanceof LocalDate finalDate)
                || !(parameters[2] instanceof Long userId)) {
            throw new IllegalArgumentException("Expected date range and user ID for movement cache key");
        }

        return userId + ":" + cacheVersion.get(userId) + ":" + initialDate + ":" + finalDate;
    }
}
