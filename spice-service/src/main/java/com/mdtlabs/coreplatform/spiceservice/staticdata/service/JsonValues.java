package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.Comparator;
import java.util.Objects;

import tools.jackson.databind.JsonNode;

/**
 * Compares form JSON by value. A number is the same number however it is written: a stored form may hold
 * {@code 8192.0} or {@code 50.0} (written by a tool that keeps numbers as decimals), and a browser that reads the
 * form and sends it back writes {@code 8192} and {@code 50}. Plain {@link JsonNode#equals(Object)} sees those as
 * different, so renaming one question looked like a change to every number in the form.
 */
final class JsonValues {

    private static final Comparator<JsonNode> BY_VALUE = (a, b) -> {
        if (a.equals(b)) {
            return 0;
        }
        if (a.isNumber() && b.isNumber()) {
            return a.decimalValue().compareTo(b.decimalValue()) == 0 ? 0 : 1;
        }
        return 1;
    };

    private JsonValues() {
    }

    /** True when {@code a} and {@code b} hold the same values (numbers compared by value); two nulls are the same. */
    static boolean same(JsonNode a, JsonNode b) {
        if (Objects.isNull(a) || Objects.isNull(b)) {
            return Objects.isNull(a) && Objects.isNull(b);
        }
        return a.equals(BY_VALUE, b);
    }
}
