package com.mdtlabs.coreplatform.adminservice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisKeyCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.serializer.JdkSerializationRedisSerializer;

class ConfigVersionServiceTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> ops = mock(ValueOperations.class);

    ConfigVersionServiceTest() {
        when(redis.opsForValue()).thenReturn(ops);
    }

    @Test
    void disabledIsNoOp() {
        @SuppressWarnings("unchecked")
        RedisTemplate<Object, Object> legacy = mock(RedisTemplate.class);
        assertTrue(new ConfigVersionService(redis, legacy, false).bump().isEmpty());
        verifyNoInteractions(redis, legacy);
    }

    @Test
    void evictsThenIncrements() {
        @SuppressWarnings("unchecked")
        RedisTemplate<Object, Object> legacy = mock(RedisTemplate.class);
        when(ops.increment("config:version")).thenReturn(3L);
        assertEquals(OptionalLong.of(3), new ConfigVersionService(redis, legacy, true).bump());
        InOrder order = inOrder(legacy, ops);
        order.verify(legacy).delete("meta");
        order.verify(legacy).delete("metaCodeDetails");
        order.verify(ops).increment("config:version");
    }

    /** The existing keys are JDK-serialized: the delete must send JDK-serialized bytes, not raw UTF-8. */
    @Test
    void deleteUsesJdkSerializedKey() {
        RedisConnectionFactory factory = mock(RedisConnectionFactory.class);
        RedisConnection connection = mock(RedisConnection.class);
        RedisKeyCommands keyCommands = mock(RedisKeyCommands.class);
        when(factory.getConnection()).thenReturn(connection);
        when(connection.keyCommands()).thenReturn(keyCommands);
        when(ops.increment("config:version")).thenReturn(1L);
        RedisTemplate<Object, Object> legacy = new RedisTemplate<>();
        legacy.setConnectionFactory(factory);
        legacy.afterPropertiesSet();
        new ConfigVersionService(redis, legacy, true).bump();
        byte[] expected = new JdkSerializationRedisSerializer().serialize("meta");
        ArgumentCaptor<byte[]> deleted = ArgumentCaptor.forClass(byte[].class);
        verify(keyCommands, atLeastOnce()).del(deleted.capture());
        assertTrue(deleted.getAllValues().stream().anyMatch(key -> Arrays.equals(key, expected)));
    }

    @Test
    void redisFailureFailsLoudly() {
        @SuppressWarnings("unchecked")
        RedisTemplate<Object, Object> legacy = mock(RedisTemplate.class);
        when(ops.increment("config:version")).thenThrow(new RuntimeException("connection refused"));
        ConfigVersionService failing = new ConfigVersionService(redis, legacy, true);
        assertThrows(RuntimeException.class, failing::bump);
    }
}
