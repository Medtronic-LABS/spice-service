package com.mdtlabs.coreplatform.spiceservice.common;

import java.io.StringWriter;
import tools.jackson.databind.json.JsonMapper;
import java.util.stream.Stream;

import tools.jackson.core.json.JsonFactory;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.ObjectReadContext;
import tools.jackson.core.ObjectWriteContext;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PncChildDTO;

/**
 * <p>
 * YesNoBooleanSerdeTest class used to test all possible positive
 * and negative cases for YesNoBooleanDeserializer and YesNoBooleanSerializer.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class YesNoBooleanSerdeTest {

    private final JsonFactory jsonFactory = new JsonFactory();
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    // ─── Deserializer – parameterized ────────────────────────────────────────────

    static Stream<Arguments> deserializeInputs() {
        return Stream.of(
                Arguments.of("yes",   Boolean.TRUE),
                Arguments.of("no",    Boolean.FALSE),
                Arguments.of("true",  Boolean.TRUE),
                Arguments.of("false", Boolean.FALSE),
                Arguments.of("YES",   Boolean.TRUE),
                Arguments.of("maybe", null)
        );
    }

    @ParameterizedTest(name = "deserialize \"{0}\" → {1}")
    @MethodSource("deserializeInputs")
    void deserialize_variousInputs_returnsExpected(String input, Boolean expected) throws Exception {
        YesNoBooleanDeserializer deserializer = new YesNoBooleanDeserializer();
        try (JsonParser parser = jsonFactory.createParser(ObjectReadContext.empty(), "\"" + input + "\"")) {
            parser.nextToken();
            Assertions.assertEquals(expected, deserializer.deserialize(parser, null));
        }
    }

    // ─── Serializer – parameterized ──────────────────────────────────────────────

    static Stream<Arguments> serializeInputs() {
        return Stream.of(
                Arguments.of(Boolean.TRUE,  "\"yes\""),
                Arguments.of(Boolean.FALSE, "\"no\""),
                Arguments.of(null,          "null")
        );
    }

    @ParameterizedTest(name = "serialize {0} → {1}")
    @MethodSource("serializeInputs")
    void serialize_variousValues_writesExpected(Boolean input, String expected) throws Exception {
        YesNoBooleanSerializer serializer = new YesNoBooleanSerializer();
        StringWriter writer = new StringWriter();
        try (JsonGenerator gen = jsonFactory.createGenerator(ObjectWriteContext.empty(), writer)) {
            serializer.serialize(input, gen, null);
        }
        Assertions.assertEquals(expected, writer.toString());
    }

    // ─── Integration tests via PncChildDTO + ObjectMapper ───────────────────────

    @Test
    void pncChildDTO_deserializesYesNoStrings() throws Exception {
        String json = "{\"congenitalDefect\":\"yes\",\"childBreastFeeding\":\"no\","
                + "\"additionalFood24Hrs\":\"yes\",\"receivedVaccine\":\"no\","
                + "\"dewormingMedicine\":\"yes\"}";
        PncChildDTO dto = objectMapper.readValue(json, PncChildDTO.class);

        Assertions.assertTrue(dto.getCongenitalDefect());
        Assertions.assertFalse(dto.getChildBreastFeeding());
        Assertions.assertTrue(dto.getAdditionalFood24Hrs());
        Assertions.assertFalse(dto.getReceivedVaccine());
        Assertions.assertTrue(dto.getDewormingMedicine());
    }

    @Test
    void pncChildDTO_serializesBooleanAsYesNo() throws Exception {
        PncChildDTO dto = new PncChildDTO();
        dto.setCongenitalDefect(Boolean.TRUE);
        dto.setChildBreastFeeding(Boolean.FALSE);
        dto.setAdditionalFood24Hrs(Boolean.TRUE);
        dto.setReceivedVaccine(Boolean.FALSE);
        dto.setDewormingMedicine(Boolean.TRUE);

        String json = objectMapper.writeValueAsString(dto);

        Assertions.assertTrue(json.contains("\"congenitalDefect\":\"yes\""));
        Assertions.assertTrue(json.contains("\"childBreastFeeding\":\"no\""));
        Assertions.assertTrue(json.contains("\"additionalFood24Hrs\":\"yes\""));
        Assertions.assertTrue(json.contains("\"receivedVaccine\":\"no\""));
        Assertions.assertTrue(json.contains("\"dewormingMedicine\":\"yes\""));
    }

    @Test
    void pncChildDTO_roundTrip_preservesValues() throws Exception {
        PncChildDTO original = new PncChildDTO();
        original.setCongenitalDefect(Boolean.TRUE);
        original.setChildBreastFeeding(Boolean.FALSE);
        original.setWeight(12);
        original.setVisitNo(2);
        original.setAnyIllness("fever");

        String json = objectMapper.writeValueAsString(original);
        PncChildDTO restored = objectMapper.readValue(json, PncChildDTO.class);

        Assertions.assertEquals(original.getCongenitalDefect(), restored.getCongenitalDefect());
        Assertions.assertEquals(original.getChildBreastFeeding(), restored.getChildBreastFeeding());
        Assertions.assertEquals(original.getWeight(), restored.getWeight());
        Assertions.assertEquals(original.getVisitNo(), restored.getVisitNo());
        Assertions.assertEquals(original.getAnyIllness(), restored.getAnyIllness());
    }

    @Test
    void pncChildDTO_deserializesTrueFalseStrings() throws Exception {
        String json = "{\"congenitalDefect\":\"true\",\"childBreastFeeding\":\"false\"}";
        PncChildDTO dto = objectMapper.readValue(json, PncChildDTO.class);

        Assertions.assertTrue(dto.getCongenitalDefect());
        Assertions.assertFalse(dto.getChildBreastFeeding());
    }
}
