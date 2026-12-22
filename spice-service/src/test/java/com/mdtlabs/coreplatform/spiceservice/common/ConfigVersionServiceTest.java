package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.OptionalLong;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class ConfigVersionServiceTest {

    @SuppressWarnings("unchecked")
    private final RedisTemplate<Object, Object> legacy = mock(RedisTemplate.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> ops = mockOps();

    @SuppressWarnings("unchecked")
    private ValueOperations<String, String> mockOps() {
        ValueOperations<String, String> mocked = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(mocked);
        return mocked;
    }

    private ConfigVersionService service(boolean enabled, long memoMs) {
        return new ConfigVersionService(redis, legacy, enabled, memoMs, 100);
    }

    @Test
    void disabledNeverTouchesRedisAndCachesLoadOnce() {
        ConfigVersionService versions = service(false, 0);
        AtomicInteger loads = new AtomicInteger();
        ConfigVersionService.Cache<Integer> cache = new ConfigVersionService.Cache<>();
        assertEquals(1, cache.get(versions, loads::incrementAndGet));
        assertEquals(1, cache.get(versions, loads::incrementAndGet));
        assertTrue(versions.bump().isEmpty());
        verifyNoInteractions(redis, legacy);
    }

    @Test
    void bumpEvictsDerivedKeysThenIncrements() {
        when(ops.increment(ConfigVersionService.KEY)).thenReturn(7L);
        ConfigVersionService versions = service(true, 2000);
        assertEquals(OptionalLong.of(7), versions.bump());
        verify(legacy).delete(Constants.META);
        verify(legacy).delete(Constants.META_CODE_DETAILS_REDIS_KEY);
        assertEquals(OptionalLong.of(7), versions.current());
        verify(ops, never()).get(any());
    }

    @Test
    void redisDownOnReadReturnsEmpty() {
        when(ops.get(ConfigVersionService.KEY)).thenThrow(new RuntimeException("connection refused"));
        assertTrue(service(true, 0).current().isEmpty());
    }

    @Test
    void slowRedisTimesOutInsteadOfStalling() {
        when(ops.get(ConfigVersionService.KEY)).thenAnswer(call -> {
            // Hold the read for 2 seconds: nothing counts this latch down, so the wait always runs out.
            boolean released = new CountDownLatch(1).await(2, TimeUnit.SECONDS);
            return released ? "0" : "1";
        });
        long start = System.currentTimeMillis();
        assertTrue(service(true, 0).current().isEmpty());
        assertTrue(System.currentTimeMillis() - start < 1000);
    }

    @Test
    void redisDownOnBumpFailsLoudly() {
        when(ops.increment(ConfigVersionService.KEY)).thenThrow(new RuntimeException("connection refused"));
        var target = service(true, 0);
        assertThrows(RuntimeException.class, target::bump);
    }

    @Test
    void missingCounterReadsAsZero() {
        when(ops.get(ConfigVersionService.KEY)).thenReturn(null);
        assertEquals(OptionalLong.of(0), service(true, 0).current());
    }

    /** Two pods share one counter: one edit plus one bump on pod A is visible on pod B with no restart. */
    @Test
    void bumpOnOnePodIsSeenByTheOther() {
        AtomicLong counter = new AtomicLong();
        when(ops.increment(ConfigVersionService.KEY)).thenAnswer(call -> counter.incrementAndGet());
        when(ops.get(ConfigVersionService.KEY)).thenAnswer(call -> String.valueOf(counter.get()));
        ConfigVersionService podA = service(true, 0);
        ConfigVersionService podB = service(true, 0);
        AtomicInteger db = new AtomicInteger(1);
        ConfigVersionService.Cache<Integer> cacheB = new ConfigVersionService.Cache<>();
        assertEquals(1, cacheB.get(podB, db::get));
        db.set(2);
        assertEquals(1, cacheB.get(podB, db::get));
        podA.bump();
        assertEquals(2, cacheB.get(podB, db::get));
    }

    @Test
    void lastKnownSurvivesRedisOutage() {
        when(ops.get(ConfigVersionService.KEY)).thenReturn("5").thenThrow(new RuntimeException("down"));
        ConfigVersionService versions = service(true, 0);
        assertEquals(OptionalLong.of(5), versions.currentOrLastKnown());
        assertTrue(versions.current().isEmpty());
        assertEquals(OptionalLong.of(5), versions.currentOrLastKnown());
    }

    @Test
    void lastKnownEmptyWhenDisabledOrNeverRead() {
        assertTrue(service(false, 0).currentOrLastKnown().isEmpty());
        when(ops.get(ConfigVersionService.KEY)).thenThrow(new RuntimeException("down"));
        assertTrue(service(true, 0).currentOrLastKnown().isEmpty());
    }
}
