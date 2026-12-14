package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOutboxClient;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SimpleAppOutboxServiceImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private SimpleAppOutboxClient client;
    private SimpleAppOutboxServiceImpl service;

    @BeforeEach
    void setUp() {
        client = mock(SimpleAppOutboxClient.class);
        service = new SimpleAppOutboxServiceImpl(client, objectMapper);
        UserContextHolder.setUserDto(user("superuser@test.com", "SUPER_ADMIN"));
    }

    @AfterEach
    void clear() {
        UserContextHolder.setUserDto(null);
    }

    private static UserContextDTO user(String name, String roleName) {
        UserContextDTO user = new UserContextDTO();
        user.setUsername(name);
        user.setId(1L);
        Role role = new Role();
        role.setName(roleName);
        user.setRoles(List.of(role));
        return user;
    }

    private static byte[] json(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private JsonNode sent(String path) {
        ArgumentCaptor<JsonNode> body = ArgumentCaptor.forClass(JsonNode.class);
        verify(client).post(eq(path), eq(10L), body.capture());
        return body.getValue();
    }

    private static void assertRefused(Runnable call, HttpStatus status, String code) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(status);
            assertThat(e.getCode()).isEqualTo(code);
        });
    }

    @Test
    void get_answersTheRowOfSimpleAppService() throws Exception {
        JsonNode row = objectMapper.readTree("{\"outbox_id\":10,\"status\":\"UNCONFIRMED\"}");
        when(client.get(10L)).thenReturn(row);

        assertThat(service.get("10")).isSameAs(row);
    }

    @Test
    void reprocess_sendsTheReasonAndAcknowledgement_butNoActor_simpleAppServiceVerifiesItFromTheAssertion() {
        service.reprocess("10", json("{\"reason\":\" verified not in SimpleApp \",\"acknowledge_duplicate_risk\":true}"));

        JsonNode body = sent(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH);
        assertThat(body.has("actor")).isFalse();
        assertThat(body.get("reason").asText()).isEqualTo("verified not in SimpleApp");
        assertThat(body.get("acknowledge_duplicate_risk").asBoolean()).isTrue();
        assertThat(body.size()).isEqualTo(2);
    }

    @Test
    void reprocess_withoutTheAcknowledgement_sendsFalse_soSimpleAppServiceRefusesAnUnconfirmedRow() {
        service.reprocess("10", json("{\"reason\":\"mapping fixed\"}"));

        assertThat(sent(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH).get("acknowledge_duplicate_risk").asBoolean()).isFalse();
    }

    @Test
    void anActorInTheBody_isRefused_theActorIsAlwaysTheAssertedUser() {
        assertRefused(() -> service.reprocess("10", json("{\"reason\":\"r\",\"actor\":\"someone else\"}")), HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        verifyNoInteractions(client);
    }

    @Test
    void reprocess_refusesAMissingReasonAndANonBooleanAcknowledgement() {
        assertRefused(() -> service.reprocess("10", json("{\"acknowledge_duplicate_risk\":true}")), HttpStatus.BAD_REQUEST,
                SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertRefused(() -> service.reprocess("10", json("{\"reason\":\"r\",\"acknowledge_duplicate_risk\":\"yes\"}")),
                HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertRefused(() -> service.reprocess("10", json("[]")), HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT);
        verifyNoInteractions(client);
    }

    @Test
    void confirmDelivered_sendsTheVerifiedVersion() {
        service.confirmDelivered("10", json("{\"reason\":\"v4 seen in SimpleApp\",\"delivered_version\":4}"));

        JsonNode body = sent(SimpleAppOutboxConstants.UPSTREAM_CONFIRM_DELIVERED_PATH);
        assertThat(body.has("actor")).isFalse();
        assertThat(body.get("reason").asText()).isEqualTo("v4 seen in SimpleApp");
        assertThat(body.get("delivered_version").asLong()).isEqualTo(4L);
        assertThat(body.size()).isEqualTo(2);
    }

    @Test
    void confirmDelivered_refusesAMissingZeroOrTextVersion() {
        for (String body : List.of("{\"reason\":\"r\"}", "{\"reason\":\"r\",\"delivered_version\":0}",
                "{\"reason\":\"r\",\"delivered_version\":\"4\"}", "{\"reason\":\"r\",\"delivered_version\":4.5}")) {
            assertThatThrownBy(() -> service.confirmDelivered("10", json(body))).isInstanceOfSatisfying(SimpleAppIntegrationException.class,
                    e -> assertThat(e.getMessage()).isEqualTo(SimpleAppOutboxConstants.MSG_DELIVERED_VERSION_REQUIRED));
        }
        verifyNoInteractions(client);
    }

    @Test
    void anOutboxIdThatIsNotAPositiveNumber_isRefused() {
        for (String id : new String[] {"0", "-1", "abc", "1".repeat(19), " "}) {
            assertThatThrownBy(() -> service.get(id)).isInstanceOfSatisfying(SimpleAppIntegrationException.class,
                    e -> assertThat(e.getMessage()).isEqualTo(SimpleAppOutboxConstants.MSG_INVALID_OUTBOX_ID));
        }
        assertRefused(() -> service.get(null), HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        verifyNoInteractions(client);
    }

    @Test
    void onlyASuperAdminMayUseIt() {
        UserContextHolder.setUserDto(user("nurse", "NURSE"));

        assertRefused(() -> service.get("10"), HttpStatus.FORBIDDEN, SimpleAppIntegrationConstants.ERR_FORBIDDEN);
        assertRefused(() -> service.reprocess("10", json("{\"reason\":\"r\"}")), HttpStatus.FORBIDDEN,
                SimpleAppIntegrationConstants.ERR_FORBIDDEN);
        assertRefused(() -> service.confirmDelivered("10", json("{\"reason\":\"r\",\"delivered_version\":4}")), HttpStatus.FORBIDDEN,
                SimpleAppIntegrationConstants.ERR_FORBIDDEN);
        verifyNoInteractions(client);
    }

    @Test
    void aRefusalOfSimpleAppServiceIsPassedOnUnchanged() {
        SimpleAppIntegrationException refusal = new SimpleAppIntegrationException(HttpStatus.CONFLICT, "RISK_NOT_ACKNOWLEDGED",
                "Outbox record 10 is UNCONFIRMED");
        when(client.post(anyString(), anyLong(), any())).thenThrow(refusal);

        assertThatThrownBy(() -> service.reprocess("10", json("{\"reason\":\"r\"}"))).isSameAs(refusal);
    }

    // ---- bulk reprocess -----------------------------------------------------------------------------------------------------

    private JsonNode sentBulk() {
        ArgumentCaptor<JsonNode> body = ArgumentCaptor.forClass(JsonNode.class);
        verify(client).bulkReprocess(body.capture());
        return body.getValue();
    }

    @Test
    void bulkReprocess_passesTheSelection_butNoActor() {
        service.bulkReprocess(json("{\"status\":\"UNCONFIRMED\",\"reason\":\" SimpleApp outage \",\"error_prefix\":\"UNCONFIRMED_OUTCOME: SERVER_ERROR\","
                + "\"parked_from\":\"2026-12-08T09:00:00Z\",\"parked_to\":\"2026-12-08T12:00:00+00:00\",\"after_outbox_id\":400,"
                + "\"limit\":100,\"acknowledge_duplicate_risk\":true}"));

        JsonNode body = sentBulk();
        assertThat(body.has("actor")).isFalse();
        assertThat(body.get("status").asText()).isEqualTo("UNCONFIRMED");
        assertThat(body.get("reason").asText()).isEqualTo("SimpleApp outage");
        assertThat(body.get("error_prefix").asText()).isEqualTo("UNCONFIRMED_OUTCOME: SERVER_ERROR");
        assertThat(body.get("parked_from").asText()).isEqualTo("2026-12-08T09:00:00Z");
        assertThat(body.get("parked_to").asText()).isEqualTo("2026-12-08T12:00:00Z");
        assertThat(body.get("after_outbox_id").asLong()).isEqualTo(400L);
        assertThat(body.get("limit").asInt()).isEqualTo(100);
        assertThat(body.get("acknowledge_duplicate_risk").asBoolean()).isTrue();
    }

    @Test
    void bulkReprocess_onlyStatusAndReasonAreRequired() {
        service.bulkReprocess(json("{\"status\":\"FAILED\",\"reason\":\"retry after outage\",\"error_prefix\":\" \"}"));

        JsonNode body = sentBulk();
        assertThat(body.has("error_prefix")).isFalse();
        assertThat(body.has("limit")).isFalse();
        assertThat(body.has("after_outbox_id")).isFalse();
        assertThat(body.get("acknowledge_duplicate_risk").asBoolean()).isFalse();
    }

    @Test
    void bulkReprocess_refusesABadSelection_beforeCallingSimpleAppService() {
        for (String bad : List.of("{\"reason\":\"r\"}", "{\"status\":\"PENDING\",\"reason\":\"r\"}",
                "{\"status\":\"SUCCESS\",\"reason\":\"r\"}", "{\"status\":\"FAILED\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"limit\":101}", "{\"status\":\"FAILED\",\"reason\":\"r\",\"limit\":0}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"limit\":\"50\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"after_outbox_id\":-1}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"after_outbox_id\":\"7\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"parked_from\":\"yesterday\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"parked_from\":\"2026-12-08T12:00:00Z\",\"parked_to\":\"2026-12-08T09:00:00Z\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"error_prefix\":42}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"error_prefix\":\"" + "x".repeat(201) + "\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"actor\":\"someone else\"}")) {
            assertRefused(() -> service.bulkReprocess(json(bad)), HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        }
        verifyNoInteractions(client);
    }

    @Test
    void bulkReprocess_isForASuperAdminOnly() {
        UserContextHolder.setUserDto(user("nurse@test.com", "PROVIDER"));

        assertRefused(() -> service.bulkReprocess(json("{\"status\":\"FAILED\",\"reason\":\"r\"}")), HttpStatus.FORBIDDEN,
                SimpleAppIntegrationConstants.ERR_FORBIDDEN);
        verifyNoInteractions(client);
    }
}
