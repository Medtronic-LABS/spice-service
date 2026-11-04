package com.mdtlabs.coreplatform.spiceservice.patient.service;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.ArrayList;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ShortTtlCacheTest {

    private static final long TTL_MILLIS = 1_000L;

    private final AtomicLong clock = new AtomicLong(10_000L);

    private ShortTtlCache<String, String> cache(int maxEntries) {
        return new ShortTtlCache<>(TTL_MILLIS, maxEntries, clock::get);
    }

    @Test
    void loadsOnceAndServesTheCachedValueUntilItExpires() {
        ShortTtlCache<String, String> cache = cache(10);
        AtomicInteger loads = new AtomicInteger();

        Assertions.assertEquals("v1", cache.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true));
        Assertions.assertEquals("v1", cache.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true));
        clock.addAndGet(TTL_MILLIS - 1);
        Assertions.assertEquals("v1", cache.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true));
        Assertions.assertEquals(1, loads.get());

        clock.addAndGet(1);
        Assertions.assertEquals("v2", cache.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true));
        Assertions.assertEquals(2, loads.get());
    }

    @Test
    void aLoaderFailureIsNotCachedAndTheNextCallRetries() {
        ShortTtlCache<String, String> cache = cache(10);
        AtomicInteger loads = new AtomicInteger();

        Assertions.assertThrows(IllegalStateException.class, () -> cache.getOrLoad("k", () -> {
            loads.incrementAndGet();
            throw new IllegalStateException("down");
        }, v -> true));
        Assertions.assertEquals(0, cache.size());

        Assertions.assertEquals("ok", cache.getOrLoad("k", () -> {
            loads.incrementAndGet();
            return "ok";
        }, v -> true));
        Assertions.assertEquals(2, loads.get());
    }

    @Test
    void aFailedReloadOfAnExpiredEntryNeverFallsBackToTheStaleValue() {
        ShortTtlCache<String, String> cache = cache(10);
        cache.getOrLoad("k", () -> "old", v -> true);
        clock.addAndGet(TTL_MILLIS);

        Assertions.assertThrows(IllegalStateException.class, () -> cache.getOrLoad("k", () -> {
            throw new IllegalStateException("down");
        }, v -> true));
        Assertions.assertEquals("fresh", cache.getOrLoad("k", () -> "fresh", v -> true));
    }

    @Test
    void valuesTheCallerRejectsAreReturnedButNotStored() {
        ShortTtlCache<String, String> cache = cache(10);
        AtomicInteger loads = new AtomicInteger();

        Assertions.assertEquals("", cache.getOrLoad("k", () -> {
            loads.incrementAndGet();
            return "";
        }, v -> !v.isEmpty()));
        Assertions.assertEquals(0, cache.size());
        cache.getOrLoad("k", () -> {
            loads.incrementAndGet();
            return "";
        }, v -> !v.isEmpty());
        Assertions.assertEquals(2, loads.get());
    }

    @Test
    void aZeroTtlOrSizeDisablesCaching() {
        AtomicInteger loads = new AtomicInteger();
        ShortTtlCache<String, String> noTtl = new ShortTtlCache<>(0L, 10, clock::get);
        ShortTtlCache<String, String> noSize = new ShortTtlCache<>(TTL_MILLIS, 0, clock::get);

        noTtl.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true);
        noTtl.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true);
        noSize.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true);
        noSize.getOrLoad("k", () -> "v" + loads.incrementAndGet(), v -> true);

        Assertions.assertEquals(4, loads.get());
        Assertions.assertEquals(0, noTtl.size());
        Assertions.assertEquals(0, noSize.size());
    }

    @Test
    void sizeStaysBoundedByDroppingExpiredThenTheOldestEntries() {
        ShortTtlCache<String, String> cache = cache(2);
        cache.getOrLoad("a", () -> "a", v -> true);
        clock.addAndGet(10);
        cache.getOrLoad("b", () -> "b", v -> true);
        clock.addAndGet(10);
        cache.getOrLoad("c", () -> "c", v -> true);

        Assertions.assertEquals(2, cache.size());
        AtomicInteger reloadsOfA = new AtomicInteger();
        cache.getOrLoad("a", () -> {
            reloadsOfA.incrementAndGet();
            return "a";
        }, v -> true);
        Assertions.assertEquals(1, reloadsOfA.get(), "the oldest entry was evicted");

        clock.addAndGet(TTL_MILLIS);
        cache.getOrLoad("d", () -> "d", v -> true);
        Assertions.assertEquals(1, cache.size(), "expired entries are dropped");
    }

    @Test
    void concurrentCallsForTheSameKeyLoadOnlyOnce() throws Exception {
        ShortTtlCache<String, String> cache = cache(10);
        int callers = 12;
        AtomicInteger loads = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch allCallersStarted = new CountDownLatch(callers);
        CountDownLatch releaseLoader = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(callers);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < callers; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    allCallersStarted.countDown();
                    return cache.getOrLoad("k", () -> {
                        loads.incrementAndGet();
                        awaitUnchecked(releaseLoader);
                        return "value";
                    }, v -> true);
                }));
            }
            start.countDown();
            // The first loader is held until every caller has reached the cache, so the others pile up on it.
            Assertions.assertTrue(allCallersStarted.await(10, TimeUnit.SECONDS));
            releaseLoader.countDown();
            for (Future<String> result : results) {
                Assertions.assertEquals("value", result.get(10, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        Assertions.assertEquals(1, loads.get());
    }

    private static void awaitUnchecked(CountDownLatch latch) {
        try {
            Assertions.assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }
}
