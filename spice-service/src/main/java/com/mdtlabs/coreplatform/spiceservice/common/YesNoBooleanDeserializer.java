package com.mdtlabs.coreplatform.spiceservice.common;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;

/**
 * Custom Jackson deserializer that accepts "yes"/"no" string values (sent by
 * the mobile client) in addition to standard "true"/"false" for Boolean fields.
 */
public class YesNoBooleanDeserializer extends StdDeserializer<Boolean> {

    public YesNoBooleanDeserializer() {
        super(Boolean.class);
    }

    @Override
    public Boolean deserialize(JsonParser p, DeserializationContext ctxt) {
        return switch (p.getString().toLowerCase().trim()) {
            case "yes", "true" -> Boolean.TRUE;
            case "no", "false" -> Boolean.FALSE;
            default -> null;
        };
    }
}
