package com.mdtlabs.coreplatform.adminservice.util;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Calls simple-app-service's internal outbox API (simple-integration-service {@code OutboxOperatorController}) with the
 * operator key pair (which opens nothing else there) and the request's {@code X-Internal-Assertion}: simple-app-service
 * verifies that auth-service assertion itself and records the SUPER_ADMIN it names as the actor, so the audit does not rest
 * on a name admin-service puts in the body. simple-app-service owns every rule (revalidation, duplicate-risk acknowledgement, the version in
 * doubt, the audit); this only carries the call and turns its answer into the SimpleApp operator APIs' error shape:
 * </p>
 * <ul>
 *   <li>a refusal (4xx whose {@code error} is a reason name, e.g. {@code NOT_PARKED}) keeps its status and reason, with the
 *       blocker as a detail;</li>
 *   <li>no URL or key pair configured, or no internal assertion for this request: 503, without calling;</li>
 *   <li>the assertion refused ({@code 403 ACTOR_NOT_VERIFIED}, e.g. expired or not a SUPER_ADMIN): kept like any refusal;</li>
 *   <li>a 404 is checked first: only {@code error} {@code NOT_FOUND} is an unknown row; any other 404 (Spring's default
 *       {@code "error":"Not Found"} body: the outbox worker, and so the API, is not enabled there) is 503;</li>
 *   <li>the key pair refused: 502; any other failure, or no answer: 502 / 503, the outcome of a write is then unknown.</li>
 * </ul>
 * <p>
 * A plain {@link RestClient}, not a Feign client: the URL may be unset, and the calls carry no user token (only the signed,
 * short-lived assertion).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 07, 2026
 */
@Component
public class SimpleAppOutboxClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final String accessKeyId;
    private final String secretAccessKey;
    private final ObjectMapper objectMapper;

    @Autowired
    public SimpleAppOutboxClient(@Value(SimpleAppOutboxConstants.PROP_SERVICE_URL) String baseUrl,
            @Value(SimpleAppOutboxConstants.PROP_ACCESS_KEY_ID) String accessKeyId,
            @Value(SimpleAppOutboxConstants.PROP_SECRET_ACCESS_KEY) String secretAccessKey,
            @Value(SimpleAppOutboxConstants.PROP_CONNECT_TIMEOUT_MS) long connectTimeoutMs,
            @Value(SimpleAppOutboxConstants.PROP_READ_TIMEOUT_MS) long readTimeoutMs, ObjectMapper objectMapper) {
        this(RestClient.builder().requestFactory(requestFactory(connectTimeoutMs, readTimeoutMs)), baseUrl, accessKeyId,
                secretAccessKey, objectMapper);
    }

    SimpleAppOutboxClient(RestClient.Builder builder, String baseUrl, String accessKeyId, String secretAccessKey,
            ObjectMapper objectMapper) {
        this.restClient = builder.build();
        this.baseUrl = trimTrailingSlash(baseUrl);
        this.accessKeyId = accessKeyId == null ? "" : accessKeyId;
        this.secretAccessKey = secretAccessKey == null ? "" : secretAccessKey;
        this.objectMapper = objectMapper;
    }

    /** One outbox row. */
    public JsonNode get(long outboxId) {
        return call(HttpMethod.GET, SimpleAppOutboxConstants.UPSTREAM_ROW_PATH, null, outboxId);
    }

    /** A write ({@code path}: reprocess or confirm-delivered) with its JSON body; answers the row as it is afterwards. */
    public JsonNode post(String path, long outboxId, JsonNode body) {
        return call(HttpMethod.POST, path, body, outboxId);
    }

    /** One page of a bulk reprocess; answers what it did ({@code requeued}, {@code refused}, {@code last_outbox_id}, {@code more}). */
    public JsonNode bulkReprocess(JsonNode body) {
        return call(HttpMethod.POST, SimpleAppOutboxConstants.UPSTREAM_BULK_REPROCESS_PATH, body);
    }

    private JsonNode call(HttpMethod method, String path, JsonNode body, Object... uriVariables) {
        if (baseUrl.isEmpty() || accessKeyId.isBlank() || secretAccessKey.isBlank()) {
            throw new SimpleAppIntegrationException(HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_NOT_CONFIGURED,
                    SimpleAppOutboxConstants.MSG_NOT_CONFIGURED);
        }
        String assertion = InternalAssertionContextHolder.get();
        if (assertion == null || assertion.isBlank()) {
            throw new SimpleAppIntegrationException(HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_NO_INTERNAL_ASSERTION,
                    SimpleAppOutboxConstants.MSG_NO_INTERNAL_ASSERTION);
        }
        boolean write = HttpMethod.POST.equals(method);
        try {
            RestClient.RequestBodySpec request = restClient.method(method).uri(baseUrl + path, uriVariables)
                    .header(SimpleAppOutboxConstants.HEADER_ACCESS_KEY_ID, accessKeyId)
                    .header(SimpleAppOutboxConstants.HEADER_SECRET_ACCESS_KEY, secretAccessKey)
                    .header(Constants.HEADER_INTERNAL_ASSERTION, assertion)
                    .accept(MediaType.APPLICATION_JSON);
            if (body != null) {
                request.contentType(MediaType.APPLICATION_JSON).body(objectMapper.writeValueAsBytes(body));
            }
            return request.exchange((sent, response) ->
                    answer(response.getStatusCode(), StreamUtils.copyToByteArray(response.getBody()), write));
        } catch (ResourceAccessException | JacksonException e) {
            Logger.logError("SimpleApp outbox API: simple-app-service could not be reached (" + e.getClass().getSimpleName() + ")");
            throw new SimpleAppIntegrationException(HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_UNAVAILABLE,
                    SimpleAppOutboxConstants.MSG_UNREACHABLE + (write ? SimpleAppOutboxConstants.MSG_OUTCOME_UNKNOWN : ""));
        }
    }

    private JsonNode answer(HttpStatusCode status, byte[] bytes, boolean write) {
        JsonNode json = parse(bytes);
        if (status.is2xxSuccessful() && json != null && json.isObject()) {
            return json;
        }
        String error = text(json, SimpleAppOutboxConstants.UPSTREAM_FIELD_ERROR);
        // A 404 before the body: Spring's own 404 (no such path, the outbox API is off) also carries an "error" field.
        if (status.value() == HttpStatus.NOT_FOUND.value() && !SimpleAppOutboxConstants.UPSTREAM_REASON_NOT_FOUND.equals(error)) {
            throw new SimpleAppIntegrationException(HttpStatus.SERVICE_UNAVAILABLE, SimpleAppOutboxConstants.ERR_OUTBOX_API_UNAVAILABLE,
                    SimpleAppOutboxConstants.MSG_OUTBOX_API_UNAVAILABLE);
        }
        HttpStatus refusal = HttpStatus.resolve(status.value());
        if (status.is4xxClientError() && error != null && refusal != null && SimpleAppOutboxConstants.UPSTREAM_REASON.matcher(error).matches()) {
            String blocker = text(json, SimpleAppOutboxConstants.UPSTREAM_FIELD_BLOCKER);
            String message = text(json, SimpleAppOutboxConstants.UPSTREAM_FIELD_MESSAGE);
            throw new SimpleAppIntegrationException(refusal, error, message == null ? error : message,
                    blocker == null ? List.of() : List.of(blocker));
        }
        if (status.value() == HttpStatus.UNAUTHORIZED.value() || status.value() == HttpStatus.FORBIDDEN.value()) {
            Logger.logError("SimpleApp outbox API: simple-app-service refused admin-service's key pair (HTTP " + status.value() + ")");
            throw new SimpleAppIntegrationException(HttpStatus.BAD_GATEWAY, SimpleAppOutboxConstants.ERR_REFUSED_CREDENTIALS,
                    SimpleAppOutboxConstants.MSG_REFUSED_CREDENTIALS);
        }
        Logger.logError("SimpleApp outbox API: simple-app-service answered HTTP " + status.value());
        throw new SimpleAppIntegrationException(HttpStatus.BAD_GATEWAY, SimpleAppOutboxConstants.ERR_UPSTREAM_FAILED,
                String.format(SimpleAppOutboxConstants.MSG_UPSTREAM_FAILED, status.value())
                        + (write ? SimpleAppOutboxConstants.MSG_OUTCOME_UNKNOWN : ""));
    }

    private JsonNode parse(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            return objectMapper.readTree(bytes);
        } catch (JacksonException _) {
            return null;
        }
    }

    private static String text(JsonNode json, String field) {
        JsonNode value = json == null ? null : json.get(field);
        return value != null && value.isString() && !value.asString().isBlank() ? value.asString() : null;
    }

    private static String trimTrailingSlash(String url) {
        String trimmed = url == null ? "" : url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static JdkClientHttpRequestFactory requestFactory(long connectTimeoutMs, long readTimeoutMs) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return factory;
    }
}
