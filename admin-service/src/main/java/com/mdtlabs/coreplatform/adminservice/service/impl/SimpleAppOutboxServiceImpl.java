package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.repository.SimpleAppOutboxStatusRepository;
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
 * <p>
 * The sync status of a record is read only, so it is answered here from the outbox table itself
 * ({@link SimpleAppOutboxStatusRepository}), without simple-app-service: it works while simple-app-service or its outbox worker is down.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 07, 2026
 */
@Service
public class SimpleAppOutboxServiceImpl implements SimpleAppOutboxService {

    private final SimpleAppOutboxClient client;
    private final SimpleAppOutboxStatusRepository outboxStatusRepository;
    private final ObjectMapper objectMapper;

    public SimpleAppOutboxServiceImpl(SimpleAppOutboxClient client, SimpleAppOutboxStatusRepository outboxStatusRepository,
            ObjectMapper objectMapper) {
        this.client = client;
        this.outboxStatusRepository = outboxStatusRepository;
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
    public JsonNode syncStatus(byte[] body) {
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        JsonNode request = SimpleAppRequestBodies.parseObject(objectMapper, body, SimpleAppOutboxConstants.SYNC_STATUS_FIELDS);
        String resourceType = optionalMatching(request, SimpleAppOutboxConstants.FIELD_RESOURCE_TYPE,
                SimpleAppOutboxConstants.RESOURCE_TYPE, SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_TYPE);
        String resourceId = optionalMatching(request, SimpleAppOutboxConstants.FIELD_RESOURCE_ID, SimpleAppOutboxConstants.RESOURCE_ID,
                SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_ID);
        Long partition = optionalPositive(request, SimpleAppOutboxConstants.FIELD_PARTITION_ID,
                SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        if (partition != null && partition > Integer.MAX_VALUE) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARTITION);
        }
        String parentPatientId = optionalMatching(request, SimpleAppOutboxConstants.FIELD_PARENT_PATIENT_ID,
                SimpleAppOutboxConstants.RESOURCE_ID, SimpleAppOutboxConstants.MSG_SYNC_STATUS_PARENT_PATIENT_ID);
        Set<String> categories = storedValues(request, SimpleAppOutboxConstants.FIELD_RESOURCE_CATEGORY,
                SimpleAppOutboxConstants.CATEGORIES_BY_FILTER, SimpleAppOutboxConstants.MSG_SYNC_STATUS_RESOURCE_CATEGORY);
        Set<String> statuses = storedValues(request, SimpleAppOutboxConstants.FIELD_STATUS,
                SimpleAppOutboxConstants.OUTBOX_STATUSES_BY_STATUS_FILTER, SimpleAppOutboxConstants.MSG_SYNC_STATUS_STATUS);
        long after = afterOutboxId(request);
        int limit = syncStatusLimit(request);
        // One row more than the page: tells whether another page follows.
        List<SimpleAppOutboxStatusRepository.OutboxRow> rows = outboxStatusRepository.find(new SimpleAppOutboxStatusRepository.Filter(
                resourceType, resourceId, partition == null ? null : partition.intValue(), parentPatientId, categories, statuses,
                after, limit + 1));
        return syncStatusPage(rows, limit);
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
        putParkedWindow(request, upstream);
        putPage(request, upstream);
        Logger.logInfo("SimpleApp outbox bulk reprocess requested for " + status + " rows");
        return client.bulkReprocess(upstream);
    }

    /** The parked window ({@code parked_from} before {@code parked_to}, both optional) of a bulk page. */
    private static void putParkedWindow(JsonNode request, ObjectNode upstream) {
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
    }

    /** Where a bulk page continues ({@code after_outbox_id}) and how many rows it takes ({@code limit}), both optional. */
    private static void putPage(JsonNode request, ObjectNode upstream) {
        long after = afterOutboxId(request);
        if (after > 0) {
            upstream.put(SimpleAppOutboxConstants.FIELD_AFTER_OUTBOX_ID, after);
        }
        JsonNode limit = request.get(SimpleAppOutboxConstants.FIELD_LIMIT);
        if (limit != null && !limit.isNull()) {
            if (!limit.isIntegralNumber() || limit.asLong() < 1 || limit.asLong() > SimpleAppOutboxConstants.BULK_MAX_LIMIT) {
                throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_LIMIT);
            }
            upstream.put(SimpleAppOutboxConstants.FIELD_LIMIT, limit.asInt());
        }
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
        } catch (DateTimeParseException _) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_PARKED_TIME);
        }
    }

    /** One page: {@code found}, {@code count}, {@code more}, {@code last_outbox_id}, {@code message} (when nothing matched), {@code records}. */
    private JsonNode syncStatusPage(List<SimpleAppOutboxStatusRepository.OutboxRow> rows, int limit) {
        boolean more = rows.size() > limit;
        List<SimpleAppOutboxStatusRepository.OutboxRow> page = more ? rows.subList(0, limit) : rows;
        ObjectNode answer = objectMapper.createObjectNode()
                .put(SimpleAppOutboxConstants.FIELD_FOUND, !page.isEmpty())
                .put(SimpleAppOutboxConstants.FIELD_COUNT, page.size())
                .put(SimpleAppOutboxConstants.FIELD_MORE, more)
                .put(SimpleAppOutboxConstants.FIELD_LAST_OUTBOX_ID, page.isEmpty() ? null : page.get(page.size() - 1).outboxId())
                .put(SimpleAppOutboxConstants.FIELD_MESSAGE, page.isEmpty() ? SimpleAppOutboxConstants.MSG_SYNC_STATUS_NOT_FOUND : null);
        ArrayNode records = answer.putArray(SimpleAppOutboxConstants.FIELD_RECORDS);
        page.forEach(row -> records.add(syncStatusOf(row)));
        return answer;
    }

    /** One record's sync status: the summary, then the row's columns unchanged. */
    private ObjectNode syncStatusOf(SimpleAppOutboxStatusRepository.OutboxRow row) {
        return objectMapper.createObjectNode()
                .put(SimpleAppOutboxConstants.FIELD_RESOURCE_TYPE, row.resourceType())
                .put(SimpleAppOutboxConstants.FIELD_RESOURCE_ID, row.resourceId())
                .put(SimpleAppOutboxConstants.FIELD_RESOURCE_CATEGORY, row.resourceCategory())
                .put(SimpleAppOutboxConstants.FIELD_PARENT_PATIENT_ID, row.parentPatientId())
                .put(SimpleAppOutboxConstants.FIELD_SYNC_STATUS, SimpleAppOutboxConstants.SYNC_STATUS_BY_OUTBOX_STATUS
                        .getOrDefault(row.status(), SimpleAppOutboxConstants.SYNC_UNKNOWN))
                .put(SimpleAppOutboxConstants.FIELD_OUTBOX_STATUS, row.status())
                .put(SimpleAppOutboxConstants.FIELD_OUTBOX_ID, row.outboxId())
                .put(SimpleAppOutboxConstants.FIELD_RESOURCE_VERSION, row.resourceVersion())
                .put(SimpleAppOutboxConstants.FIELD_DISPATCHED_VERSION, row.dispatchedVersion())
                .put(SimpleAppOutboxConstants.FIELD_RETRY_COUNT, row.retryCount())
                .put(SimpleAppOutboxConstants.FIELD_NEXT_RETRY_AT, text(row.nextRetryAt()))
                .put(SimpleAppOutboxConstants.FIELD_LAST_ERROR, row.lastError())
                .put(SimpleAppOutboxConstants.FIELD_PARTITION_ID, row.partitionId())
                .put(SimpleAppOutboxConstants.FIELD_CREATED_AT, text(row.createdAt()))
                .put(SimpleAppOutboxConstants.FIELD_UPDATED_AT, text(row.updatedAt()));
    }

    private static String text(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    /**
     * An optional text field: null when absent or JSON null; otherwise trimmed and matching {@code pattern} (a JSON number is
     * taken as its digits, e.g. an id sent as 123), else refused.
     */
    private static String optionalMatching(JsonNode request, String field, Pattern pattern, String message) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = SimpleAppRequestBodies.scalar(value);
        if (text == null || !pattern.matcher(text).matches()) {
            throw SimpleAppRequestBodies.invalid(message);
        }
        return text;
    }

    /**
     * Where a page starts ({@code after_outbox_id}): absent, JSON null or 0 = from the start; otherwise the previous answer's
     * {@code last_outbox_id}, a positive JSON whole number. Anything else is refused.
     */
    private static long afterOutboxId(JsonNode request) {
        JsonNode value = request.get(SimpleAppOutboxConstants.FIELD_AFTER_OUTBOX_ID);
        if (value == null || value.isNull()) {
            return 0;
        }
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 0) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_BULK_AFTER);
        }
        return value.asLong();
    }

    /** An optional positive JSON whole number: null when absent or JSON null, else refused when not one. */
    private static Long optionalPositive(JsonNode request, String field, String message) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        Long number = value.isIntegralNumber() ? SimpleAppRequestBodies.positiveLong(value) : null;
        if (number == null) {
            throw SimpleAppRequestBodies.invalid(message);
        }
        return number;
    }

    /**
     * The stored values an optional filter selects, looked up by name in any case ({@code status}: a sync or an outbox status;
     * {@code resource_category}); empty = any. A name that is not in {@code storedByFilter} is refused.
     */
    private static Set<String> storedValues(JsonNode request, String field, Map<String, Set<String>> storedByFilter, String message) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return Set.of();
        }
        String name = value.isTextual() ? value.asText().trim().toUpperCase(Locale.ROOT) : "";
        Set<String> stored = storedByFilter.get(name);
        if (stored == null) {
            throw SimpleAppRequestBodies.invalid(message);
        }
        return stored;
    }

    /** The optional page size, 1-100, default 50. */
    private static int syncStatusLimit(JsonNode request) {
        JsonNode limit = request.get(SimpleAppOutboxConstants.FIELD_LIMIT);
        if (limit == null || limit.isNull()) {
            return SimpleAppOutboxConstants.SYNC_STATUS_DEFAULT_LIMIT;
        }
        if (!limit.isIntegralNumber() || limit.asLong() < 1 || limit.asLong() > SimpleAppOutboxConstants.SYNC_STATUS_MAX_LIMIT) {
            throw SimpleAppRequestBodies.invalid(SimpleAppOutboxConstants.MSG_SYNC_STATUS_LIMIT);
        }
        return limit.asInt();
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
