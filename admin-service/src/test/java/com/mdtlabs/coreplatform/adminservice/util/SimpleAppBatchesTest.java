package com.mdtlabs.coreplatform.adminservice.util;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleAppBatchesTest {

    @Test
    void keysAreSplitIntoChunks_distinct_inFirstSeenOrder_withoutNulls() {
        assertThat(SimpleAppBatches.chunks(Arrays.asList("a", "b", null, "a", "c", "d", "e"), 2))
                .containsExactly(List.of("a", "b"), List.of("c", "d"), List.of("e"));
    }

    @Test
    void noKeys_noChunks() {
        assertThat(SimpleAppBatches.chunks(List.of(), 1000)).isEmpty();
    }

    @Test
    void aBatchSizeBelowOne_isRefused() {
        List<String> keys = List.of("a");
        assertThatThrownBy(() -> SimpleAppBatches.chunks(keys, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
