package com.mdtlabs.coreplatform.spiceservice.common;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;

import java.io.IOException;

/**
 * Custom Jackson deserializer that accepts "yes"/"no" string values (sent by
 * the mobile client) in addition to standard "true"/"false" for Boolean fields.
 */
public class YesNoBooleanDeserializer extends StdDeserializer<Boolean> {

    public YesNoBooleanDeserializer() {
        super(Boolean.class);
    }

    @Override
    public Boolean deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        return switch (p.getText().toLowerCase().trim()) {
            case "yes", "true" -> Boolean.TRUE;
            case "no", "false" -> Boolean.FALSE;
            default -> null;
        };
    }
}
