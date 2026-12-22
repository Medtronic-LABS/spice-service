package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/** Form JSON compared by value: a number written as 50.0 is the same as 50. */
class JsonValuesTest {

    private static JsonNode json(String text) {
        return ClinicalFormAdminService.parse(text, "test");
    }

    @Test
    void numbersAreComparedByValueInsideObjectsAndLists() {
        assertTrue(JsonValues.same(json("{\"a\":50.0,\"b\":[8192.0,{\"c\":-1.0}]}"), json("{\"a\":50,\"b\":[8192,{\"c\":-1}]}")));
        assertTrue(JsonValues.same(json("{\"a\":1.50}"), json("{\"a\":1.5}")));
    }

    @Test
    void realDifferencesStillCount() {
        assertFalse(JsonValues.same(json("{\"a\":10.5}"), json("{\"a\":10}")));
        assertFalse(JsonValues.same(json("{\"a\":50}"), json("{\"a\":\"50\"}")));
        assertFalse(JsonValues.same(json("{\"a\":[1,2]}"), json("{\"a\":[2,1]}")));
        assertFalse(JsonValues.same(json("{\"a\":1}"), json("{\"a\":1,\"b\":1}")));
        assertFalse(JsonValues.same(json("{\"a\":1}"), null));
        assertTrue(JsonValues.same(null, null));
    }
}
