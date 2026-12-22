package com.krev.finances.infrastructure.configuration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class MovementCacheVersion {
    private static final String VERSION_KEY_PREFIX = "movementByPeriod:version:";

    private final StringRedisTemplate redisTemplate;

    public MovementCacheVersion(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public long get(Long userId) {
        String version = redisTemplate.opsForValue().get(versionKey(userId));
        return version == null ? 0L : Long.parseLong(version);
    }

    public void invalidate(Long userId) {
        redisTemplate.opsForValue().increment(versionKey(userId));
    }

    private String versionKey(Long userId) {
        return VERSION_KEY_PREFIX + userId;
    }
}
