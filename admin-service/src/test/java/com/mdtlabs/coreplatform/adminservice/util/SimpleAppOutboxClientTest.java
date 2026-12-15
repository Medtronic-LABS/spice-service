package com.mdtlabs.coreplatform.adminservice.util;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SimpleAppOutboxClientTest {

    private static final String BASE = "http://simpleappservice:8095";
    private static final String ROW = BASE + "/integration/outbox/10";
    private static final String ASSERTION = "header.claims.signature";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockRestServiceServer server;
    private SimpleAppOutboxClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new SimpleAppOutboxClient(builder, BASE + "/", "key-id", "secret", objectMapper);
        InternalAssertionContextHolder.set(ASSERTION);
    }

    @AfterEach
    void clear() {
        InternalAssertionContextHolder.clear();
    }

    private static void assertRefused(Runnable call, HttpStatus status, String code) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(status);
            assertThat(e.getCode()).isEqualTo(code);
        });
    }

    private JsonNode body() throws IOException {
        return objectMapper.readTree("{\"reason\":\"r\",\"acknowledge_duplicate_risk\":true}");
    }

    @Test
    void get_sendsTheOperatorKeyPairAndTheAssertion_andAnswersTheRow() {
        server.expect(requestTo(ROW)).andExpect(method(HttpMethod.GET))
                .andExpect(header("accessKeyId", "key-id")).andExpect(header("secretAccessKey", "secret"))
                .andExpect(header("X-Internal-Assertion", ASSERTION))
                .andRespond(withSuccess("{\"outbox_id\":10,\"status\":\"UNCONFIRMED\",\"dispatched_version\":4}", MediaType.APPLICATION_JSON));

        JsonNode row = client.get(10);

        assertThat(row.get("status").asText()).isEqualTo("UNCONFIRMED");
        assertThat(row.get("dispatched_version").asLong()).isEqualTo(4L);
        server.verify();
    }

    @Test
    void post_sendsTheJsonBody_andTheAssertion() throws Exception {
        server.expect(requestTo(ROW + "/reprocess")).andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Assertion", ASSERTION))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"reason\":\"r\",\"acknowledge_duplicate_risk\":true}"))
                .andRespond(withSuccess("{\"outbox_id\":10,\"status\":\"PENDING\"}", MediaType.APPLICATION_JSON));

        assertThat(client.post(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH, 10, body()).get("status").asText()).isEqualTo("PENDING");
        server.verify();
    }

    @Test
    void bulkReprocess_postsThePage_withTheOperatorKeyPairAndTheAssertion() throws Exception {
        server.expect(requestTo(BASE + "/integration/outbox/bulk-reprocess")).andExpect(method(HttpMethod.POST))
                .andExpect(header("accessKeyId", "key-id")).andExpect(header("X-Internal-Assertion", ASSERTION))
                .andExpect(content().json("{\"status\":\"UNCONFIRMED\",\"reason\":\"outage\",\"limit\":100}"))
                .andRespond(withSuccess("{\"requeued\":100,\"refused\":0,\"last_outbox_id\":812,\"more\":true}", MediaType.APPLICATION_JSON));

        JsonNode page = client.bulkReprocess(objectMapper.readTree("{\"status\":\"UNCONFIRMED\",\"reason\":\"outage\",\"limit\":100}"));

        assertThat(page.get("last_outbox_id").asLong()).isEqualTo(812L);
        assertThat(page.get("more").asBoolean()).isTrue();
        server.verify();
    }

    @Test
    void aRefusedBulkPage_keepsSimpleAppServicesReason() throws Exception {
        JsonNode request = objectMapper.readTree("{\"status\":\"UNCONFIRMED\",\"reason\":\"outage\"}");
        server.expect(requestTo(BASE + "/integration/outbox/bulk-reprocess")).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON).body("{\"error\":\"RISK_NOT_ACKNOWLEDGED\",\"message\":\"acknowledge\"}"));

        assertRefused(() -> client.bulkReprocess(request), HttpStatus.CONFLICT, "RISK_NOT_ACKNOWLEDGED");
    }

    @Test
    void aRefusalKeepsItsStatusAndReason_withTheBlockerAsDetail() {
        server.expect(requestTo(ROW + "/reprocess")).andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"PREREQUISITE_FAILED\",\"message\":\"Outbox record 10 is still blocked\",\"blocker\":\"MAPPING_MISSING\"}"));

        assertThatThrownBy(() -> client.post(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH, 10, body()))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getCode()).isEqualTo("PREREQUISITE_FAILED");
                    assertThat(e.getMessage()).isEqualTo("Outbox record 10 is still blocked");
                    assertThat(e.getDetails()).containsExactly("MAPPING_MISSING");
                });
    }

    @Test
    void withoutAnAssertionForThisRequest_nothingIsCalled() throws IOException {
        JsonNode request = body();
        for (String missing : new String[] {null, "", " "}) {
            InternalAssertionContextHolder.set(missing);

            assertRefused(() -> client.get(10), HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_NO_INTERNAL_ASSERTION);
            assertRefused(() -> client.post(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH, 10, request), HttpStatus.SERVICE_UNAVAILABLE,
                    SimpleAppOutboxConstants.ERR_NO_INTERNAL_ASSERTION);
        }
        server.verify();
    }

    @Test
    void anUnverifiedOperator_isPassedOnAsSimpleAppServicesRefusal() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body("{\"status\":403,\"error\":\"ACTOR_NOT_VERIFIED\",\"message\":\"The operator could not be verified\"}"));

        assertThatThrownBy(() -> client.get(10)).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(e.getCode()).isEqualTo("ACTOR_NOT_VERIFIED");
            assertThat(e.getMessage()).isEqualTo("The operator could not be verified");
        });
    }

    @Test
    void anUnknownRowIs404_withoutDetails() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"NOT_FOUND\",\"message\":\"No outbox record 10\"}"));

        assertThatThrownBy(() -> client.get(10)).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(e.getDetails()).isEmpty();
        });
    }

    @Test
    void a404WithoutAReason_meansTheOutboxApiIsNotEnabled() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.NOT_FOUND)
                .body("{\"timestamp\":\"t\",\"status\":404,\"path\":\"/integration/outbox/10\"}"));

        assertRefused(() -> client.get(10), HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_OUTBOX_API_UNAVAILABLE);
    }

    @Test
    void springsDefault404Body_withItsErrorPhrase_meansTheOutboxApiIsNotEnabled_notAnUnknownRow() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                .body("{\"timestamp\":\"2026-12-08T10:00:00.000+00:00\",\"status\":404,\"error\":\"Not Found\","
                        + "\"path\":\"/integration/outbox/10\"}"));

        assertRefused(() -> client.get(10), HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_OUTBOX_API_UNAVAILABLE);
    }

    @Test
    void springsDefaultErrorBodyOnOther4xx_isNotPassedOnAsARefusal() throws IOException {
        JsonNode request = body();
        server.expect(requestTo(ROW + "/reprocess")).andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                .body("{\"timestamp\":\"t\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/integration/outbox/10/reprocess\"}"));

        assertRefused(() -> client.post(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH, 10, request), HttpStatus.BAD_GATEWAY,
                SimpleAppOutboxConstants.ERR_UPSTREAM_FAILED);
    }

    @Test
    void aRefusedKeyPair_withSpringsDefaultBody_isStill502() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body("{\"timestamp\":\"t\",\"status\":403,\"error\":\"Forbidden\",\"path\":\"/integration/outbox/10\"}"));

        assertRefused(() -> client.get(10), HttpStatus.BAD_GATEWAY, SimpleAppOutboxConstants.ERR_REFUSED_CREDENTIALS);
    }

    @Test
    void aRefusedKeyPairIs502() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("{\"status\":401,\"message\":\"Unauthorized\"}"));

        assertRefused(() -> client.get(10), HttpStatus.BAD_GATEWAY, SimpleAppOutboxConstants.ERR_REFUSED_CREDENTIALS);
    }

    @Test
    void aServerError_ofAWrite_saysTheOutcomeIsUnknown() {
        server.expect(requestTo(ROW + "/confirm-delivered")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).body("not json"));

        assertThatThrownBy(() -> client.post(SimpleAppOutboxConstants.UPSTREAM_CONFIRM_DELIVERED_PATH, 10, body()))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(e.getCode()).isEqualTo(SimpleAppOutboxConstants.ERR_UPSTREAM_FAILED);
                    assertThat(e.getMessage()).contains("500").endsWith(SimpleAppOutboxConstants.MSG_OUTCOME_UNKNOWN);
                });
    }

    @Test
    void anEmptySuccess_isAFailure() {
        server.expect(requestTo(ROW)).andRespond(withStatus(HttpStatus.OK));

        assertThatThrownBy(() -> client.get(10)).isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
            assertThat(e.getCode()).isEqualTo(SimpleAppOutboxConstants.ERR_UPSTREAM_FAILED);
            assertThat(e.getMessage()).doesNotContain(SimpleAppOutboxConstants.MSG_OUTCOME_UNKNOWN);
        });
    }

    @Test
    void noAnswer_is503() {
        server.expect(requestTo(ROW + "/reprocess")).andRespond(withException(new IOException("connection refused")));

        assertThatThrownBy(() -> client.post(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH, 10, body()))
                .isInstanceOfSatisfying(SimpleAppIntegrationException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(e.getCode()).isEqualTo(SimpleAppOutboxConstants.ERR_UNAVAILABLE);
                    assertThat(e.getMessage()).endsWith(SimpleAppOutboxConstants.MSG_OUTCOME_UNKNOWN);
                });
    }

    @Test
    void withoutUrlOrKeyPair_nothingIsCalled() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer unused = MockRestServiceServer.bindTo(builder).build();

        for (SimpleAppOutboxClient unconfigured : new SimpleAppOutboxClient[] {
                new SimpleAppOutboxClient(builder, " ", "key-id", "secret", objectMapper),
                new SimpleAppOutboxClient(builder, BASE, null, "secret", objectMapper),
                new SimpleAppOutboxClient(builder, BASE, "key-id", "", objectMapper),
                new SimpleAppOutboxClient("", "", "", 1000, 1000, objectMapper)}) {
            assertRefused(() -> unconfigured.get(10), HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_NOT_CONFIGURED);
        }
        unused.verify();
    }
}
