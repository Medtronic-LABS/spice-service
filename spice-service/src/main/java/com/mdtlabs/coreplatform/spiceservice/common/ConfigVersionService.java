package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * UHIS-3194: single Redis counter shared by all pods. Writers call {@link #bump()}, readers hold a
 * {@link Cache} that reloads when the counter moves.
 * <p>
 * Behind {@code config.version.enabled} (default false). While disabled, {@link #current()} is always empty and
 * {@link #bump()} is a no-op, so every {@link Cache} loads once and never reloads: today's behaviour, no Redis traffic.
 */
@Service
public class ConfigVersionService {

    static final String KEY = "config:version";
    /** Redis keys holding derived config; evicted on every bump so a reload cannot read a stale copy. */
    private static final String[] DERIVED_KEYS = {Constants.META, Constants.META_CODE_DETAILS_REDIS_KEY};

    private final StringRedisTemplate redis;
    /** Default (JDK) key serializer: the existing {@code meta} / {@code metaCodeDetails} keys are JDK-serialized, a String delete misses them. */
    private final RedisTemplate<Object, Object> legacyKeys;
    private final boolean enabled;
    /** Max age of the per-pod memo of the version: bounds both the Redis GET rate and how late a pod sees a bump. */
    private final long memoMs;
    /** Pool defaults make a failing Redis call take about 2 s; the version read must not stall requests that long. */
    private final long commandTimeoutMs;
    private volatile long memoVersion;
    private volatile long memoAt;

    @Autowired
    public ConfigVersionService(RedisConnectionFactory factory,
                                @Value("${config.version.enabled:false}") boolean enabled,
                                @Value("${config.version.memo-ms:2000}") long memoMs,
                                @Value("${config.version.command-timeout-ms:300}") long commandTimeoutMs) {
        this(new StringRedisTemplate(factory), legacyTemplate(factory), enabled, memoMs, commandTimeoutMs);
    }

    ConfigVersionService(StringRedisTemplate redis, RedisTemplate<Object, Object> legacyKeys, boolean enabled,
                         long memoMs, long commandTimeoutMs) {
        this.redis = redis;
        this.legacyKeys = legacyKeys;
        this.enabled = enabled;
        this.memoMs = memoMs;
        this.commandTimeoutMs = commandTimeoutMs;
    }

    private static RedisTemplate<Object, Object> legacyTemplate(RedisConnectionFactory factory) {
        RedisTemplate<Object, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.afterPropertiesSet();
        return template;
    }

    /** False while config.version.enabled is off: readers then keep their legacy, unversioned behaviour. */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Evicts derived keys, then increments. Evict first: a reader that sees the new version must rebuild.
     * Returns empty when disabled. Throws when Redis fails: a write path must not report success without the bump.
     */
    public OptionalLong bump() {
        if (!enabled) {
            return OptionalLong.empty();
        }
        for (String key : DERIVED_KEYS) {
            legacyKeys.delete(key);
        }
        Long version = redis.opsForValue().increment(KEY);
        memoVersion = version;
        memoAt = System.currentTimeMillis();
        return OptionalLong.of(version);
    }

    /** Current version; empty when disabled or Redis is unreachable (callers keep serving what they have). */
    public OptionalLong current() {
        if (!enabled) {
            return OptionalLong.empty();
        }
        long now = System.currentTimeMillis();
        if (memoAt != 0 && now - memoAt < memoMs) {
            return OptionalLong.of(memoVersion);
        }
        try {
            String value = CompletableFuture.supplyAsync(() -> redis.opsForValue().get(KEY))
                    .get(commandTimeoutMs, TimeUnit.MILLISECONDS);
            memoVersion = value == null ? 0 : Long.parseLong(value);
            memoAt = now;
            return OptionalLong.of(memoVersion);
        } catch (Exception exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            Logger.logError("config:version read failed, serving last good config: " + exception.getMessage(), exception);
            return OptionalLong.empty();
        }
    }

    /** Like {@link #current()} but falls back to the last version read when Redis is down; empty if never read or disabled. */
    public OptionalLong currentOrLastKnown() {
        OptionalLong current = current();
        if (current.isPresent() || !enabled || memoAt == 0) {
            return current;
        }
        return OptionalLong.of(memoVersion);
    }

    /** Per-pod holder of one config value, reloaded when {@code config:version} changes. */
    public static class Cache<T> {
        private final AtomicReference<T> value = new AtomicReference<>();
        private volatile long version = -1;

        public T get(ConfigVersionService versions, Supplier<T> loader) {
            OptionalLong current = versions.current();
            if (current.isEmpty()) {
                // Redis down or flag off: last good value if we have one, otherwise load once (DB is the source of truth).
                if (value.get() == null) {
                    value.set(loader.get());
                }
                return value.get();
            }
            if (value.get() == null || current.getAsLong() != version) {
                // version read BEFORE the load: a bump during the load makes the next read reload again.
                T loaded = loader.get();
                value.set(loaded);
                version = current.getAsLong();
            }
            return value.get();
        }
    }
}
