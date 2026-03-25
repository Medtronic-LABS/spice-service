package com.mdtlabs.coreplatform.spiceservice.common;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;

import java.io.IOException;

/**
 * Custom Jackson serializer that writes Boolean values as "yes"/"no" strings
 * to match the mobile client's expected format.
 */
public class YesNoBooleanSerializer extends StdSerializer<Boolean> {

    public YesNoBooleanSerializer() {
        super(Boolean.class);
    }

    @Override
    public void serialize(Boolean value, JsonGenerator gen, SerializerProvider provider) throws IOException {
        if (value == null) {
            gen.writeNull();
        } else {
            gen.writeString(Boolean.TRUE.equals(value) ? "yes" : "no");
        }
    }
}
