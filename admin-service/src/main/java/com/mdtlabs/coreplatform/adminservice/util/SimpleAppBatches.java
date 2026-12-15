package com.mdtlabs.coreplatform.adminservice.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * <p>
 * Splits the keys of a batched lookup into chunks, so one query carries at most {@code size} ids instead of one query per row.
 * Duplicate and null keys are dropped; the first occurrence keeps its order.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 08, 2026
 */
public final class SimpleAppBatches {

    private SimpleAppBatches() {
    }

    /**
     * @param size the most keys per chunk, at least 1
     * @return the distinct non-null keys in chunks of at most {@code size}; empty for no keys
     */
    public static <T> List<List<T>> chunks(Collection<T> keys, int size) {
        if (size < 1) {
            throw new IllegalArgumentException("The batch size must be at least 1, was " + size);
        }
        List<T> distinct = new ArrayList<>(new LinkedHashSet<>(keys));
        distinct.removeIf(java.util.Objects::isNull);
        List<List<T>> chunks = new ArrayList<>();
        for (int from = 0; from < distinct.size(); from += size) {
            chunks.add(new ArrayList<>(distinct.subList(from, Math.min(distinct.size(), from + size))));
        }
        return chunks;
    }
}
