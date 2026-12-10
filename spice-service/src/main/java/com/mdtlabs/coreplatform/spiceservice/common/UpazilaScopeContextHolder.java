package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * <p>
 * Holds the Upazila (chiefdom) id a TeleCounsellor request is scoped to, for the current thread.
 * {@code FeignConfig} sends it to fhir-mapper as {@link Constants#HEADER_UPAZILA_ID}, where it is
 * resolved to the Upazila's district FHIR partition so the request does not search {@code _ALL}.
 * </p>
 * <p>
 * Plain {@code ThreadLocal}: use {@link #wrap(Supplier)} for {@code CompletableFuture.supplyAsync(...)}
 * tasks that call fhir-mapper, since the value does not cross executor threads on its own.
 * </p>
 */
public final class UpazilaScopeContextHolder {

    private static final ThreadLocal<Long> UPAZILA_ID = new ThreadLocal<>();

    private UpazilaScopeContextHolder() {
    }

    public static void set(Long upazilaId) {
        UPAZILA_ID.set(upazilaId);
    }

    public static Long get() {
        return UPAZILA_ID.get();
    }

    public static void clear() {
        UPAZILA_ID.remove();
    }

    /**
     * Runs {@code supplier} with the given Upazila id set (when non-null) and always clears it afterwards.
     * A null id runs the supplier untouched, so callers without an Upazila keep the legacy {@code _ALL} read.
     */
    public static <T> T callScoped(Long upazilaId, Supplier<T> supplier) {
        if (Objects.isNull(upazilaId)) {
            return supplier.get();
        }
        UPAZILA_ID.set(upazilaId);
        try {
            return supplier.get();
        } finally {
            UPAZILA_ID.remove();
        }
    }

    /**
     * Captures the calling thread's Upazila id and re-applies it on the thread that runs {@code supplier},
     * clearing it afterwards.
     */
    public static <T> Supplier<T> wrap(Supplier<T> supplier) {
        Long upazilaId = UPAZILA_ID.get();
        if (Objects.isNull(upazilaId)) {
            return supplier;
        }
        return () -> {
            UPAZILA_ID.set(upazilaId);
            try {
                return supplier.get();
            } finally {
                UPAZILA_ID.remove();
            }
        };
    }
}
