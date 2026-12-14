package com.mdtlabs.coreplatform.adminservice.util;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleAppRequestBodiesTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static JsonNode parse(String json) {
        return SimpleAppRequestBodies.parseObject(MAPPER, json.getBytes(StandardCharsets.UTF_8), Set.of("partition_id", "reason", "dry_run"));
    }

    private static HttpStatus statusOf(Runnable call) {
        try {
            call.run();
            return null;
        } catch (SimpleAppIntegrationException e) {
            return e.getStatus();
        }
    }

    @Test
    void readsAJsonBodyWithinTheLimit() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContentType("application/json;charset=UTF-8");
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));

        assertThat(SimpleAppRequestBodies.readJson(request, 10)).isEqualTo("{}".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void refusesNonJsonAndOversizedBodies() {
        MockHttpServletRequest text = new MockHttpServletRequest();
        text.setContentType("text/plain");
        MockHttpServletRequest broken = new MockHttpServletRequest();
        broken.setContentType("not a type");
        MockHttpServletRequest big = new MockHttpServletRequest();
        big.setContentType("application/json");
        big.setContent(new byte[20]);

        assertThat(statusOf(() -> SimpleAppRequestBodies.readJson(text, 10))).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(statusOf(() -> SimpleAppRequestBodies.readJson(broken, 10))).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(statusOf(() -> SimpleAppRequestBodies.readJson(new MockHttpServletRequest(), 10))).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(statusOf(() -> SimpleAppRequestBodies.readJson(big, 10))).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @Test
    void parsesAnObject_andRefusesUnknownFieldsOrNonObjects() {
        assertThat(parse("{\"partition_id\":49}").get("partition_id").asInt()).isEqualTo(49);
        assertThatThrownBy(() -> parse("{\"other\":1}")).isInstanceOf(SimpleAppIntegrationException.class).hasMessageContaining("not valid");
        assertThatThrownBy(() -> parse("[]")).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> parse("{")).isInstanceOf(SimpleAppIntegrationException.class);
        byte[] empty = new byte[0];
        Set<String> noFields = Set.of();
        assertThatThrownBy(() -> SimpleAppRequestBodies.parseObject(MAPPER, empty, noFields)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    @Test
    void partitionMustBeAPositiveJsonNumber() {
        assertThat(SimpleAppRequestBodies.requirePartition(parse("{\"partition_id\":49}"))).isEqualTo(49);
        JsonNode text = parse("{\"partition_id\":\"49\"}");
        JsonNode zero = parse("{\"partition_id\":0}");
        JsonNode tooBig = parse("{\"partition_id\":3000000000}");
        assertThatThrownBy(() -> SimpleAppRequestBodies.requirePartition(text)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> SimpleAppRequestBodies.requirePartition(zero)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> SimpleAppRequestBodies.requirePartition(tooBig)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    @Test
    void textBooleanAndRunId() {
        assertThat(SimpleAppRequestBodies.requireText(parse("{\"reason\":\" ok \"}"), "reason", 5)).isEqualTo("ok");
        JsonNode tooLong = parse("{\"reason\":\"toolong\"}");
        assertThatThrownBy(() -> SimpleAppRequestBodies.requireText(tooLong, "reason", 5)).isInstanceOf(SimpleAppIntegrationException.class);
        assertThat(SimpleAppRequestBodies.optionalBoolean(parse("{}"), "dry_run")).isFalse();
        assertThat(SimpleAppRequestBodies.optionalBoolean(parse("{\"dry_run\":true}"), "dry_run")).isTrue();
        JsonNode notBoolean = parse("{\"dry_run\":\"yes\"}");
        assertThatThrownBy(() -> SimpleAppRequestBodies.optionalBoolean(notBoolean, "dry_run")).isInstanceOf(SimpleAppIntegrationException.class);
        assertThat(SimpleAppRequestBodies.requireRunId("7")).isEqualTo(7);
        assertThatThrownBy(() -> SimpleAppRequestBodies.requireRunId("7a")).isInstanceOf(SimpleAppIntegrationException.class);
        assertThatThrownBy(() -> SimpleAppRequestBodies.requireRunId(null)).isInstanceOf(SimpleAppIntegrationException.class);
    }

    @Test
    void scalarsAndPositiveNumbers() {
        JsonNodeFactory f = JsonNodeFactory.instance;
        assertThat(SimpleAppRequestBodies.positiveLong(f.numberNode(5))).isEqualTo(5L);
        assertThat(SimpleAppRequestBodies.positiveLong(f.textNode("06"))).isEqualTo(6L);
        assertThat(SimpleAppRequestBodies.positiveLong(f.numberNode(0))).isNull();
        assertThat(SimpleAppRequestBodies.positiveLong(f.textNode("1".repeat(19)))).isNull();
        assertThat(SimpleAppRequestBodies.scalar(f.booleanNode(true))).isNull();
        assertThat(SimpleAppRequestBodies.scalar(f.textNode("  "))).isNull();
        assertThat(SimpleAppRequestBodies.scalar(null)).isNull();
        assertThat(SimpleAppRequestBodies.clip("abcdef", 3)).isEqualTo("abc");
        assertThat(SimpleAppRequestBodies.clip(null, 3)).isNull();
    }
}
