package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Small in-process, bounded cache whose entries expire a fixed time after they were loaded. It follows the
 * pattern already used for the member-discovery cache in fhir-mapper ({@code ConcurrentHashMap} + expiry
 * record + {@code compute} + max-entries eviction) so no cache library is added.
 * <ul>
 *   <li><b>Only loads the caller accepts are stored.</b> A loader that throws stores nothing, so a failed
 *   lookup is never cached and the next call retries. A value the {@code cacheable} predicate rejects (for
 *   example an unresolved or empty result) is returned but not stored.</li>
 *   <li><b>One load per key at a time.</b> {@code compute} serialises concurrent callers of the same key, so
 *   the others reuse the value the first one loaded instead of repeating the call.</li>
 *   <li><b>No stale fallback.</b> An expired entry is never returned.</li>
 *   <li>A ttl or max size of zero or less disables caching: every call loads.</li>
 * </ul>
 * Cached values must be immutable.
 *
 * @param <K> key type
 * @param <V> immutable value type
 */
final class ShortTtlCache<K, V> {

    private record Entry<V>(V value, long expiresAtMillis) {
    }

    private final Map<K, Entry<V>> entries = new ConcurrentHashMap<>();

    private final long ttlMillis;

    private final int maxEntries;

    private final LongSupplier clockMillis;

    ShortTtlCache(long ttlMillis, int maxEntries, LongSupplier clockMillis) {
        this.ttlMillis = ttlMillis;
        this.maxEntries = maxEntries;
        this.clockMillis = clockMillis;
    }

    /**
     * @param key       cache key
     * @param loader    loads the value on a miss; may throw, in which case nothing is cached
     * @param cacheable decides whether a freshly loaded value may be stored
     * @return the cached value, or the freshly loaded one
     */
    V getOrLoad(K key, Supplier<V> loader, Predicate<V> cacheable) {
        if (ttlMillis <= 0 || maxEntries <= 0) {
            return loader.get();
        }
        Entry<V> hit = entries.get(key);
        if (Objects.nonNull(hit) && !isExpired(hit)) {
            return hit.value();
        }
        AtomicReference<V> result = new AtomicReference<>();
        entries.compute(key, (ignoredKey, previous) -> {
            if (Objects.nonNull(previous) && !isExpired(previous)) {
                result.set(previous.value());
                return previous;
            }
            V loaded = loader.get();
            result.set(loaded);
            return cacheable.test(loaded) ? new Entry<>(loaded, clockMillis.getAsLong() + ttlMillis) : null;
        });
        evict();
        return result.get();
    }

    int size() {
        return entries.size();
    }

    private boolean isExpired(Entry<V> entry) {
        return clockMillis.getAsLong() >= entry.expiresAtMillis();
    }

    /** Drops expired entries, then the entries closest to expiry until the size cap is respected. */
    private void evict() {
        entries.entrySet().removeIf(entry -> isExpired(entry.getValue()));
        while (entries.size() > maxEntries) {
            K oldestKey = null;
            long oldestExpiry = Long.MAX_VALUE;
            for (Map.Entry<K, Entry<V>> entry : entries.entrySet()) {
                if (entry.getValue().expiresAtMillis() < oldestExpiry) {
                    oldestExpiry = entry.getValue().expiresAtMillis();
                    oldestKey = entry.getKey();
                }
            }
            if (Objects.isNull(oldestKey)) {
                break;
            }
            entries.remove(oldestKey);
        }
    }
}
