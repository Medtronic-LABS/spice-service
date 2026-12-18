package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppOutboxStatusRepository;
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
    private static final java.time.Instant AT = java.time.Instant.parse("2026-12-14T09:10:00Z");
    private static final java.time.Instant UPDATED = java.time.Instant.parse("2026-12-14T09:10:02Z");

    private SimpleAppOutboxClient client;
    private SimpleAppOutboxStatusRepository outboxStatus;
    private SimpleAppOutboxServiceImpl service;

    @BeforeEach
    void setUp() {
        client = mock(SimpleAppOutboxClient.class);
        outboxStatus = mock(SimpleAppOutboxStatusRepository.class);
        service = new SimpleAppOutboxServiceImpl(client, outboxStatus, objectMapper);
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
        assertThat(body.get("reason").asString()).isEqualTo("verified not in SimpleApp");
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

    private static SimpleAppOutboxStatusRepository.OutboxRow outboxRow(long outboxId, String status, String lastError) {
        return new SimpleAppOutboxStatusRepository.OutboxRow(outboxId, "Observation", "100000000052", 3, null, status, 2, AT, lastError, 27,
                AT, UPDATED, "100000000007", "BLOOD_PRESSURE");
    }

    private SimpleAppOutboxStatusRepository.Filter searched() {
        ArgumentCaptor<SimpleAppOutboxStatusRepository.Filter> filter = ArgumentCaptor.forClass(SimpleAppOutboxStatusRepository.Filter.class);
        verify(outboxStatus).find(filter.capture());
        return filter.getValue();
    }

    @Test
    void syncStatus_ofOneRecord_readsTheOutboxRow_withoutSimpleAppService_andSummarisesItsStatus() {
        when(outboxStatus.find(any())).thenReturn(List.of(outboxRow(41, "BLOCKED", "DISTRICT_NOT_LIVE (partition:27)")));

        JsonNode answer = service.syncStatus(json("{\"resource_type\":\" Observation \",\"resource_id\":\" 100000000052 \",\"partition_id\":27}"));

        assertThat(searched()).isEqualTo(new SimpleAppOutboxStatusRepository.Filter("Observation", "100000000052", 27, null, Set.of(), Set.of(), 0, 51));
        assertThat(answer.get("found").asBoolean()).isTrue();
        assertThat(answer.get("count").asInt()).isEqualTo(1);
        assertThat(answer.get("more").asBoolean()).isFalse();
        assertThat(answer.get("last_outbox_id").asLong()).isEqualTo(41L);
        assertThat(answer.get("message").isNull()).isTrue();
        JsonNode record = answer.get("records").get(0);
        assertThat(record.get("sync_status").asString()).isEqualTo("BLOCKED");
        assertThat(record.get("outbox_status").asString()).isEqualTo("BLOCKED");
        assertThat(record.get("outbox_id").asLong()).isEqualTo(41L);
        assertThat(record.get("resource_type").asString()).isEqualTo("Observation");
        assertThat(record.get("resource_id").asString()).isEqualTo("100000000052");
        assertThat(record.get("parent_patient_id").asString()).isEqualTo("100000000007");
        assertThat(record.get("resource_category").asString()).isEqualTo("BLOOD_PRESSURE");
        assertThat(record.get("resource_version").asLong()).isEqualTo(3L);
        assertThat(record.get("dispatched_version").isNull()).isTrue();
        assertThat(record.get("retry_count").asInt()).isEqualTo(2);
        assertThat(record.get("last_error").asString()).isEqualTo("DISTRICT_NOT_LIVE (partition:27)");
        assertThat(record.get("partition_id").asInt()).isEqualTo(27);
        assertThat(record.get("next_retry_at").asString()).isEqualTo("2026-12-14T09:10:00Z");
        assertThat(record.get("updated_at").asString()).isEqualTo("2026-12-14T09:10:02Z");
        verifyNoInteractions(client);
    }

    @Test
    void syncStatus_withAnEmptyBody_isTheFirstPageOfEveryRecord() {
        when(outboxStatus.find(any())).thenReturn(List.of());

        service.syncStatus(json("{}"));

        assertThat(searched()).isEqualTo(new SimpleAppOutboxStatusRepository.Filter(null, null, null, null, Set.of(), Set.of(), 0,
                SimpleAppOutboxConstants.SYNC_STATUS_DEFAULT_LIMIT + 1));
    }

    @Test
    void syncStatus_byStatus_takesASyncOrAnOutboxStatus_inAnyCase() {
        java.util.Map<String, Set<String>> expected = java.util.Map.of("SENT", Set.of("SUCCESS"), "success", Set.of("SUCCESS"),
                "Rejected", Set.of("FAILED"), "FAILED", Set.of("FAILED"), "BLOCKED", Set.of("BLOCKED"),
                " in_progress ", Set.of("PENDING", "PROCESSING"), "PENDING", Set.of("PENDING"), "UNCONFIRMED", Set.of("UNCONFIRMED"),
                "EXCLUDED", Set.of("EXCLUDED"));
        when(outboxStatus.find(any())).thenReturn(List.of());
        expected.forEach((status, outbox) -> {
            service.syncStatus(json("{\"status\":\"" + status + "\",\"partition_id\":27}"));
            ArgumentCaptor<SimpleAppOutboxStatusRepository.Filter> filter = ArgumentCaptor.forClass(SimpleAppOutboxStatusRepository.Filter.class);
            verify(outboxStatus, org.mockito.Mockito.atLeastOnce()).find(filter.capture());
            assertThat(filter.getValue().statuses()).as(status).isEqualTo(outbox);
            assertThat(filter.getValue().partitionId()).isEqualTo(27);
            assertThat(filter.getValue().resourceType()).isNull();
        });
    }

    @Test
    void syncStatus_byPatientAndCategory_takesThePlainIdAndTheCategoryInAnyCase() {
        when(outboxStatus.find(any())).thenReturn(List.of());

        service.syncStatus(json("{\"parent_patient_id\":\" 888577 \",\"resource_category\":\" blood_glucose \"}"));

        assertThat(searched()).isEqualTo(new SimpleAppOutboxStatusRepository.Filter(null, null, null, "888577",
                Set.of("BLOOD_GLUCOSE"), Set.of(), 0, 51));
    }

    @Test
    void syncStatus_byADiagnosis_alsoFindsAConditionThatNamesBoth() {
        when(outboxStatus.find(any())).thenReturn(List.of());

        service.syncStatus(json("{\"resource_category\":\"HYPERTENSION\"}"));

        assertThat(searched().resourceCategories()).containsExactlyInAnyOrder("HYPERTENSION", "HYPERTENSION,DIABETES");
    }

    @Test
    void syncStatus_ofARowProcessedBeforeThePatientWasStored_answersNulls() {
        when(outboxStatus.find(any())).thenReturn(List.of(new SimpleAppOutboxStatusRepository.OutboxRow(1, "Patient", "1", 1, null,
                "SUCCESS", 0, AT, null, 27, AT, UPDATED, null, null)));

        JsonNode row = service.syncStatus(json("{}")).get("records").get(0);

        assertThat(row.get("parent_patient_id").isNull()).isTrue();
        assertThat(row.get("resource_category").isNull()).isTrue();
    }

    @Test
    void syncStatus_pages_withMoreAndWhereToContinue() {
        when(outboxStatus.find(any())).thenReturn(List.of(outboxRow(5, "FAILED", "PERMANENT: HTTP 422"), outboxRow(9, "FAILED", null),
                outboxRow(12, "FAILED", null)));

        JsonNode answer = service.syncStatus(json("{\"status\":\"REJECTED\",\"limit\":2,\"after_outbox_id\":4}"));

        assertThat(searched()).isEqualTo(new SimpleAppOutboxStatusRepository.Filter(null, null, null, null, Set.of(), Set.of("FAILED"), 4, 3));
        assertThat(answer.get("count").asInt()).isEqualTo(2);
        assertThat(answer.get("more").asBoolean()).isTrue();
        assertThat(answer.get("last_outbox_id").asLong()).isEqualTo(9L);
        assertThat(answer.get("records")).hasSize(2);
        assertThat(answer.get("records").get(0).get("sync_status").asString()).isEqualTo("REJECTED");
        assertThat(answer.get("records").get(0).get("last_error").asString()).isEqualTo("PERMANENT: HTTP 422");
    }

    @Test
    void syncStatus_mapsEveryOutboxStatus() {
        java.util.Map<String, String> expected = java.util.Map.of("SUCCESS", "SENT", "FAILED", "REJECTED", "BLOCKED", "BLOCKED",
                "PENDING", "IN_PROGRESS", "PROCESSING", "IN_PROGRESS", "UNCONFIRMED", "UNCONFIRMED", "EXCLUDED", "EXCLUDED",
                "SOMETHING_NEW", "UNKNOWN");
        expected.forEach((outbox, sync) -> {
            when(outboxStatus.find(any())).thenReturn(List.of(outboxRow(1, outbox, null)));
            assertThat(service.syncStatus(json("{}")).get("records").get(0).get("sync_status").asString()).as(outbox).isEqualTo(sync);
        });
    }

    @Test
    void syncStatus_withNothingMatching_isAnsweredNotRefused() {
        when(outboxStatus.find(any())).thenReturn(List.of());

        JsonNode answer = service.syncStatus(json("{\"resource_type\":\"Patient\",\"resource_id\":999}"));

        assertThat(searched().resourceId()).isEqualTo("999");
        assertThat(answer.get("found").asBoolean()).isFalse();
        assertThat(answer.get("count").asInt()).isZero();
        assertThat(answer.get("more").asBoolean()).isFalse();
        assertThat(answer.get("last_outbox_id").isNull()).isTrue();
        assertThat(answer.get("records")).isEmpty();
        assertThat(answer.get("message").asString()).isEqualTo(SimpleAppOutboxConstants.MSG_SYNC_STATUS_NOT_FOUND);
    }

    @Test
    void syncStatus_refusesAMalformedFilter_beforeTheLookup() {
        java.util.Map<String, String> refused = new java.util.LinkedHashMap<>();
        refused.put("{\"resource_type\":\"patient\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_TYPE);
        refused.put("{\"resource_type\":true}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_TYPE);
        refused.put("{\"resource_type\":\"  \"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_TYPE);
        refused.put("{\"resource_id\":\"Patient/1\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_ID);
        refused.put("{\"resource_id\":\"1/_history/2\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_ID);
        refused.put("{\"partition_id\":0}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        refused.put("{\"partition_id\":-27}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        refused.put("{\"partition_id\":\"27\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        refused.put("{\"partition_id\":27.5}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        refused.put("{\"partition_id\":3000000000}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        refused.put("{\"parent_patient_id\":\"Patient/1\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARENT_PATIENT_ID);
        refused.put("{\"parent_patient_id\":\"\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARENT_PATIENT_ID);
        refused.put("{\"resource_category\":\"STROKE\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_CATEGORY);
        refused.put("{\"resource_category\":1}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_CATEGORY);
        refused.put("{\"status\":\"DONE\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_STATUS);
        refused.put("{\"status\":\"NOT_FOUND\"}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_STATUS);
        refused.put("{\"status\":1}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_STATUS);
        refused.put("{\"limit\":0}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_LIMIT);
        refused.put("{\"limit\":101}", SimpleAppOutboxConstants.MSG_SYNC_STATUS_LIMIT);
        refused.put("{\"after_outbox_id\":-1}", SimpleAppOutboxConstants.MSG_BULK_AFTER);
        refused.put("{\"after_outbox_id\":1.5}", SimpleAppOutboxConstants.MSG_BULK_AFTER);
        refused.put("{\"after_outbox_id\":\"7\"}", SimpleAppOutboxConstants.MSG_BULK_AFTER);
        refused.put("{\"after_outbox_id\":99999999999999999999}", SimpleAppOutboxConstants.MSG_BULK_AFTER);
        refused.forEach((body, message) -> assertThatThrownBy(() -> service.syncStatus(json(body))).as(body)
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> assertThat(e.getMessage()).isEqualTo(message)));
        assertRefused(() -> service.syncStatus(json("{\"resource_type\":\"Patient\",\"reason\":\"x\"}")),
                HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST);
        assertRefused(() -> service.syncStatus(json("[]")), HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT);
        verifyNoInteractions(outboxStatus, client);
    }

    @Test
    void syncStatus_theJavadocExample_withAfterOutboxIdZero_startsFromTheBeginning() {
        when(outboxStatus.find(any())).thenReturn(List.of());

        JsonNode answer = service.syncStatus(json("{\"resource_type\": \"Patient\", \"resource_id\": \"123\", \"partition_id\": 27,"
                + " \"status\": \"BLOCKED\", \"limit\": 50, \"after_outbox_id\": 0}"));

        assertThat(searched()).isEqualTo(new SimpleAppOutboxStatusRepository.Filter("Patient", "123", 27, null, Set.of(), Set.of("BLOCKED"), 0, 51));
        assertThat(answer.get("found").asBoolean()).isFalse();
    }

    @Test
    void syncStatus_takesJsonNullAsNotGiven() {
        when(outboxStatus.find(any())).thenReturn(List.of());

        service.syncStatus(json("{\"resource_type\":null,\"resource_id\":null,\"partition_id\":null,\"parent_patient_id\":null,"
                + "\"resource_category\":null,\"status\":null,\"limit\":null,"
                + "\"after_outbox_id\":null}"));

        assertThat(searched()).isEqualTo(new SimpleAppOutboxStatusRepository.Filter(null, null, null, null, Set.of(), Set.of(), 0, 51));
    }

    @Test
    void confirmDelivered_sendsTheVerifiedVersion() {
        service.confirmDelivered("10", json("{\"reason\":\"v4 seen in SimpleApp\",\"delivered_version\":4}"));

        JsonNode body = sent(SimpleAppOutboxConstants.UPSTREAM_CONFIRM_DELIVERED_PATH);
        assertThat(body.has("actor")).isFalse();
        assertThat(body.get("reason").asString()).isEqualTo("v4 seen in SimpleApp");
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
        assertRefused(() -> service.syncStatus(json("{}")), HttpStatus.FORBIDDEN,
                SimpleAppIntegrationConstants.ERR_FORBIDDEN);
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
        assertThat(body.get("status").asString()).isEqualTo("UNCONFIRMED");
        assertThat(body.get("reason").asString()).isEqualTo("SimpleApp outage");
        assertThat(body.get("error_prefix").asString()).isEqualTo("UNCONFIRMED_OUTCOME: SERVER_ERROR");
        assertThat(body.get("parked_from").asString()).isEqualTo("2026-12-08T09:00:00Z");
        assertThat(body.get("parked_to").asString()).isEqualTo("2026-12-08T12:00:00Z");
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
    void bulkReprocess_theJavadocExample_withAfterOutboxIdZero_startsFromTheBeginning() {
        service.bulkReprocess(json("{\"status\": \"UNCONFIRMED\", \"reason\": \"outage\", \"after_outbox_id\": 0, \"limit\": 50,"
                + " \"acknowledge_duplicate_risk\": true}"));

        JsonNode body = sentBulk();
        assertThat(body.has("after_outbox_id")).as("0 = from the start, which simple-app-service assumes when absent").isFalse();
        assertThat(body.get("limit").asInt()).isEqualTo(50);
    }

    @Test
    void bulkReprocess_refusesABadSelection_beforeCallingSimpleAppService() {
        for (String bad : List.of("{\"reason\":\"r\"}", "{\"status\":\"PENDING\",\"reason\":\"r\"}",
                "{\"status\":\"SUCCESS\",\"reason\":\"r\"}", "{\"status\":\"FAILED\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"limit\":101}", "{\"status\":\"FAILED\",\"reason\":\"r\",\"limit\":0}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"limit\":\"50\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"after_outbox_id\":-1}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"after_outbox_id\":\"7\"}",
                "{\"status\":\"FAILED\",\"reason\":\"r\",\"after_outbox_id\":2.5}",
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
