package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.time.Instant;
import java.time.format.DateTimeParseException;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppOutboxService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOutboxClient;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Implementation of {@link SimpleAppOutboxService}: SUPER_ADMIN check, request validation, then one call to simple-app-service,
 * which applies the rules and writes the audit (actor, reason, previous and new status). The actor is not sent: simple-app-service
 * takes it from auth-service's assertion of this request, which {@link SimpleAppOutboxClient} forwards. Nothing is written here, so a refusal of
 * simple-app-service changes nothing anywhere.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 07, 2026
 */
@Service
public class SimpleAppOutboxServiceImpl implements SimpleAppOutboxService {

    private final SimpleAppOutboxClient client;
    private final ObjectMapper objectMapper;

    public SimpleAppOutboxServiceImpl(SimpleAppOutboxClient client, ObjectMapper objectMapper) {
        this.client = client;
        this.objectMapper = objectMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonNode get(String outboxId) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return client.get(outboxId(outboxId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonNode reprocess(String outboxId, byte[] body) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        long id = outboxId(outboxId);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, SimpleAppOutboxConstants.REPROCESS_FIELDS);
        String reason = SimpleAppRequestBodies.requireText(request, SimpleAppOutboxConstants.FIELD_REASON,
                SimpleAppSpiceLinkConstants.MAX_REASON_LENGTH);
        boolean acknowledged = SimpleAppRequestBodies.optionalBoolean(request, SimpleAppOutboxConstants.FIELD_ACKNOWLEDGE_DUPLICATE_RISK);
        ObjectNode upstream = upstreamRequest(reason)
                .put(SimpleAppOutboxConstants.FIELD_ACKNOWLEDGE_DUPLICATE_RISK, acknowledged);
        Logger.logInfo("SimpleApp outbox reprocess requested for outbox row " + id);
        return client.post(SimpleAppOutboxConstants.UPSTREAM_REPROCESS_PATH, id, upstream);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonNode confirmDelivered(String outboxId, byte[] body) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        long id = outboxId(outboxId);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, SimpleAppOutboxConstants.CONFIRM_DELIVERED_FIELDS);
        String reason = SimpleAppRequestBodies.requireText(request, SimpleAppOutboxConstants.FIELD_REASON,
                SimpleAppSpiceLinkConstants.MAX_REASON_LENGTH);
        JsonNode version = request.get(SimpleAppOutboxConstants.FIELD_DELIVERED_VERSION);
        Long deliveredVersion = version != null && version.isIntegralNumber() ? SimpleAppRequestBodies.positiveLong(version) : null;
        if (deliveredVersion == null) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_DELIVERED_VERSION_REQUIRED);
        }
        ObjectNode upstream = upstreamRequest(reason).put(SimpleAppOutboxConstants.FIELD_DELIVERED_VERSION, deliveredVersion);
        Logger.logInfo("SimpleApp outbox confirm-delivered requested for outbox row " + id + ", version " + deliveredVersion);
        return client.post(SimpleAppOutboxConstants.UPSTREAM_CONFIRM_DELIVERED_PATH, id, upstream);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonNode bulkReprocess(byte[] body) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, SimpleAppOutboxConstants.BULK_REPROCESS_FIELDS);
        String status = SimpleAppRequestBodies.scalar(request.get(SimpleAppOutboxConstants.FIELD_STATUS));
        if (status == null || !SimpleAppOutboxConstants.BULK_STATUSES.contains(status)) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_STATUS);
        }
        String reason = SimpleAppRequestBodies.requireText(request, SimpleAppOutboxConstants.FIELD_REASON,
                SimpleAppSpiceLinkConstants.MAX_REASON_LENGTH);
        ObjectNode upstream = upstreamRequest(reason)
                .put(SimpleAppOutboxConstants.FIELD_STATUS, status)
                .put(SimpleAppOutboxConstants.FIELD_ACKNOWLEDGE_DUPLICATE_RISK,
                        SimpleAppRequestBodies.optionalBoolean(request, SimpleAppOutboxConstants.FIELD_ACKNOWLEDGE_DUPLICATE_RISK));
        String errorPrefix = optionalText(request, SimpleAppOutboxConstants.FIELD_ERROR_PREFIX);
        if (errorPrefix != null) {
            upstream.put(SimpleAppOutboxConstants.FIELD_ERROR_PREFIX, errorPrefix);
        }
        Instant from = optionalInstant(request, SimpleAppOutboxConstants.FIELD_PARKED_FROM);
        Instant to = optionalInstant(request, SimpleAppOutboxConstants.FIELD_PARKED_TO);
        if (from != null && to != null && !from.isBefore(to)) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_PARKED_TIME);
        }
        if (from != null) {
            upstream.put(SimpleAppOutboxConstants.FIELD_PARKED_FROM, from.toString());
        }
        if (to != null) {
            upstream.put(SimpleAppOutboxConstants.FIELD_PARKED_TO, to.toString());
        }
        JsonNode after = request.get(SimpleAppOutboxConstants.FIELD_AFTER_OUTBOX_ID);
        if (after != null && !after.isNull()) {
            Long afterId = after.isIntegralNumber() ? SimpleAppRequestBodies.positiveLong(after) : null;
            if (afterId == null) {
                throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_AFTER);
            }
            upstream.put(SimpleAppOutboxConstants.FIELD_AFTER_OUTBOX_ID, afterId);
        }
        JsonNode limit = request.get(SimpleAppOutboxConstants.FIELD_LIMIT);
        if (limit != null && !limit.isNull()) {
            if (!limit.isIntegralNumber() || limit.asLong() < 1 || limit.asLong() > SimpleAppOutboxConstants.BULK_MAX_LIMIT) {
                throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_LIMIT);
            }
            upstream.put(SimpleAppOutboxConstants.FIELD_LIMIT, limit.asInt());
        }
        Logger.logInfo("SimpleApp outbox bulk reprocess requested for " + status + " rows");
        return client.bulkReprocess(upstream);
    }

    private static String optionalText(JsonNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isTextual() || value.asText().length() > SimpleAppOutboxConstants.BULK_MAX_ERROR_PREFIX_LENGTH) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_ERROR_PREFIX);
        }
        return value.asText().isBlank() ? null : value.asText();
    }

    private static Instant optionalInstant(JsonNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        try {
            return Instant.parse(value.asText());
        } catch (DateTimeParseException e) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_PARKED_TIME);
        }
    }

    private ObjectNode upstreamRequest(String reason) {
        return objectMapper.createObjectNode().put(SimpleAppOutboxConstants.FIELD_REASON, reason);
    }

    private static long outboxId(String outboxId) {
        Long id = SimpleAppRequestBodies.positiveLong(outboxId == null ? null : TextNode.valueOf(outboxId));
        if (id == null) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_INVALID_OUTBOX_ID);
        }
        return id;
    }
}
