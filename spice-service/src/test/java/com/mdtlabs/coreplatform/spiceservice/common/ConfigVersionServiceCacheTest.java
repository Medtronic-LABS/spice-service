package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class ConfigVersionServiceCacheTest {

    private final ConfigVersionService versions = mock(ConfigVersionService.class);
    private final AtomicInteger loads = new AtomicInteger();
    private final ConfigVersionService.Cache<String> cache = new ConfigVersionService.Cache<>();

    private String get() {
        return cache.get(versions, () -> "v" + loads.incrementAndGet());
    }

    @Test
    void reloadsOnlyWhenVersionMoves() {
        when(versions.current()).thenReturn(OptionalLong.of(1));
        assertEquals("v1", get());
        assertEquals("v1", get());
        when(versions.current()).thenReturn(OptionalLong.of(2));
        assertEquals("v2", get());
    }

    @Test
    void redisDownKeepsLastGoodValueAndDoesNotReload() {
        when(versions.current()).thenReturn(OptionalLong.of(1));
        assertEquals("v1", get());
        when(versions.current()).thenReturn(OptionalLong.empty());
        assertEquals("v1", get());
        assertEquals(1, loads.get());
    }

    @Test
    void redisDownOnColdStartLoadsOnceFromDb() {
        when(versions.current()).thenReturn(OptionalLong.empty());
        assertEquals("v1", get());
        assertEquals("v1", get());
        assertEquals(1, loads.get());
    }

    @Test
    void recoversToCurrentVersionAfterRedisReturns() {
        when(versions.current()).thenReturn(OptionalLong.empty());
        assertEquals("v1", get());
        when(versions.current()).thenReturn(OptionalLong.of(5));
        assertEquals("v2", get());
        assertEquals("v2", get());
    }
}
