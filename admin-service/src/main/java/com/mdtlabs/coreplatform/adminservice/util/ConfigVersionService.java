package com.mdtlabs.coreplatform.adminservice.util;

import java.util.OptionalLong;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * UHIS-3195: writer side of the {@code config:version} contract owned by spice-service's {@code ConfigVersionService}
 * (UHIS-3194). Same key, same eviction list; keep the two in step. Deliberately a per-service copy, not a
 * common-service class, to avoid the all-services rebuild.
 * <p>
 * Behind {@code config.version.enabled} (default false): while disabled {@link #bump()} is a no-op.
 */
@Service
public class ConfigVersionService {

    static final String KEY = "config:version";
    /** Must match spice-service {@code Constants.META} and {@code META_CODE_DETAILS_REDIS_KEY}. */
    private static final String[] DERIVED_KEYS = {"meta", "metaCodeDetails"};

    private final StringRedisTemplate redis;
    /** Default (JDK) key serializer: the existing derived keys are JDK-serialized, a String delete silently misses them. */
    private final RedisTemplate<Object, Object> legacyKeys;
    private final boolean enabled;

    @Autowired
    public ConfigVersionService(RedisConnectionFactory factory,
                                @Value("${config.version.enabled:false}") boolean enabled) {
        this(new StringRedisTemplate(factory), legacyTemplate(factory), enabled);
    }

    ConfigVersionService(StringRedisTemplate redis, RedisTemplate<Object, Object> legacyKeys, boolean enabled) {
        this.redis = redis;
        this.legacyKeys = legacyKeys;
        this.enabled = enabled;
    }

    private static RedisTemplate<Object, Object> legacyTemplate(RedisConnectionFactory factory) {
        RedisTemplate<Object, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * Evicts derived keys, then increments. Evict first: a reader that sees the new version must rebuild.
     * Empty when disabled. Throws when Redis fails: a write path must not report success without the bump.
     */
    public OptionalLong bump() {
        if (!enabled) {
            return OptionalLong.empty();
        }
        for (String key : DERIVED_KEYS) {
            legacyKeys.delete(key);
        }
        return OptionalLong.of(redis.opsForValue().increment(KEY));
    }
}
