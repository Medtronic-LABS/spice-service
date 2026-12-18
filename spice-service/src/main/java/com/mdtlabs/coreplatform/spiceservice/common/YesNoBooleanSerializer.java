package com.mdtlabs.coreplatform.spiceservice.common;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;

/**
 * Custom Jackson serializer that writes Boolean values as "yes"/"no" strings
 * to match the mobile client's expected format.
 */
public class YesNoBooleanSerializer extends StdSerializer<Boolean> {

    public YesNoBooleanSerializer() {
        super(Boolean.class);
    }

    @Override
    public void serialize(Boolean value, JsonGenerator gen, SerializationContext provider) {
        if (value == null) {
            gen.writeNull();
        } else {
            gen.writeString(Boolean.TRUE.equals(value) ? "yes" : "no");
        }
    }
}
