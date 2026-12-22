package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.spiceservice.common.Repository.MetaCodeDetailsRepository;

/** UHIS-3200: {@code MetaUtils.getCodeDetails} reloads on a {@code config:version} change, only behind the flag. */
class MetaUtilsConfigVersionTest {

    /** Stands in for the shared Redis list {@code metaCodeDetails}: delete clears it, leftPush adds an entry. */
    private final List<Object> sharedList = new ArrayList<>();
    private final MetaCodeDetailsRepository repository = mock(MetaCodeDetailsRepository.class);
    @SuppressWarnings("unchecked")
    private final RedisTemplate<String, Map<String, MetaCodeDetails>> redis = mock(RedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ListOperations<String, Map<String, MetaCodeDetails>> list = mock(ListOperations.class);

    @BeforeEach
    void setUp() {
        when(redis.opsForList()).thenReturn(list);
        when(redis.delete(Constants.META_CODE_DETAILS_REDIS_KEY)).thenAnswer(call -> {
            sharedList.clear();
            return true;
        });
        when(list.leftPush(eq(Constants.META_CODE_DETAILS_REDIS_KEY), any())).thenAnswer(call -> {
            sharedList.add(call.getArgument(1));
            return (long) sharedList.size();
        });
        MetaCodeDetails code = new MetaCodeDetails();
        code.setName("a");
        when(repository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(List.of(code));
    }

    /** One "pod": its own MetaUtils (own holder) over the shared Redis list and DB. */
    private MetaUtils pod(ConfigVersionService versions) {
        MetaUtils metaUtils = new MetaUtils();
        ReflectionTestUtils.setField(metaUtils, "metaCodeDetailsRepository", repository);
        ReflectionTestUtils.setField(metaUtils, "redisTemplate", redis);
        ReflectionTestUtils.setField(metaUtils, "configVersionService", versions);
        return metaUtils;
    }

    private ConfigVersionService enabled(long version) {
        ConfigVersionService versions = mock(ConfigVersionService.class);
        when(versions.isEnabled()).thenReturn(true);
        when(versions.current()).thenReturn(OptionalLong.of(version));
        return versions;
    }

    @Test
    void loadsOnceThenReloadsWhenVersionMoves() {
        ConfigVersionService versions = enabled(1);
        MetaUtils pod = pod(versions);
        Map<String, MetaCodeDetails> first = pod.getCodeDetails();
        assertSame(first, pod.getCodeDetails());
        verify(repository, times(1)).findAllByIsActiveTrueAndIsDeletedFalse();
        verify(list, never()).range(any(), anyLong(), anyLong());
        when(versions.current()).thenReturn(OptionalLong.of(2));
        pod.getCodeDetails();
        verify(repository, times(2)).findAllByIsActiveTrueAndIsDeletedFalse();
    }

    @Test
    void replacesSharedListDeleteThenPush() {
        pod(enabled(1)).getCodeDetails();
        InOrder order = inOrder(redis, list);
        order.verify(redis).delete(Constants.META_CODE_DETAILS_REDIS_KEY);
        order.verify(list).leftPush(eq(Constants.META_CODE_DETAILS_REDIS_KEY), any());
        assertEquals(1, sharedList.size());
    }

    /** Two pods cold-start against the same list: it must end with one entry, not one per pod. */
    @Test
    void coldStartRaceBetweenTwoPodsLeavesOneEntry() {
        pod(enabled(1)).getCodeDetails();
        pod(enabled(1)).getCodeDetails();
        assertEquals(1, sharedList.size());
    }

    @Test
    void redisDownKeepsLastGoodCodes() {
        ConfigVersionService versions = enabled(1);
        MetaUtils pod = pod(versions);
        Map<String, MetaCodeDetails> first = pod.getCodeDetails();
        when(versions.current()).thenReturn(OptionalLong.empty());
        assertSame(first, pod.getCodeDetails());
        verify(repository, times(1)).findAllByIsActiveTrueAndIsDeletedFalse();
    }

    /** Flag off: the legacy per-call Redis read, no version service use, no delete/replace of the list. */
    @Test
    void flagOffKeepsLegacyPerCallRedisRead() {
        ConfigVersionService versions = mock(ConfigVersionService.class);
        when(versions.isEnabled()).thenReturn(false);
        MetaCodeDetails code = new MetaCodeDetails();
        code.setName("legacy");
        Map<String, MetaCodeDetails> cached = Map.of("legacy", code);
        when(list.range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE))
                .thenReturn(List.of(cached));
        MetaUtils pod = pod(versions);
        assertSame(cached, pod.getCodeDetails());
        assertSame(cached, pod.getCodeDetails());
        verify(list, times(2)).range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);
        verify(redis, never()).delete(any(String.class));
        verify(versions, never()).current();
    }
}
