package com.mdtlabs.coreplatform.adminservice.service;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * <p>
 * Controlled manual reprocessing of the SimpleApp outbox (UHIS-3105), for a SUPER_ADMIN. simple-app-service owns the outbox and
 * every rule (it revalidates the row, requires the duplicate-risk acknowledgement for an UNCONFIRMED row, checks the version in
 * doubt and writes the audit); admin-service authenticates the operator, validates the request and passes the operator's
 * username as the actor.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 07, 2026
 */
public interface SimpleAppOutboxService {

    /**
     * @param outboxId the outbox row's id, as given in the path
     * @return the row: status, resource version, version in doubt ({@code dispatched_version}), retries, last error
     */
    JsonNode get(String outboxId);

    /**
     * <p>
     * Read only: the SimpleApp sync status of outbox records, a page at a time in {@code outbox_id} order. Every filter is
     * optional: {@code resource_type}, {@code resource_id}, {@code partition_id} (district code), {@code parent_patient_id} (the
     * patient's FHIR id), {@code resource_category} (e.g. HYPERTENSION) and {@code status} (SENT, REJECTED, BLOCKED, IN_PROGRESS,
     * UNCONFIRMED, EXCLUDED, or an outbox status). Each record carries its {@code sync_status} next to the row's own {@code outbox_status}, {@code last_error} (the rejection or block reason) and timestamps. Nothing matching is
     * answered with {@code found: false} and an empty {@code records}, not refused.
     * </p>
     *
     * @param body JSON, every field optional: {@code {"resource_type": "Patient", "resource_id": "123", "partition_id": 27,
     *             "parent_patient_id": "123", "resource_category": "PATIENT", "status": "BLOCKED", "limit": 50, "after_outbox_id": 0}}
     * @return {@code {"found", "count", "more", "last_outbox_id", "message", "records": [...]}}; repeat with
     *         {@code after_outbox_id = last_outbox_id} while {@code more} is true
     */
    JsonNode syncStatus(byte[] body);

    /**
     * <p>
     * Queues a parked row (BLOCKED, DEAD_LETTER, UNCONFIRMED, EXCLUDED) again after simple-app-service revalidated it. An
     * UNCONFIRMED row is only resent with {@code acknowledge_duplicate_risk: true}: SimpleApp may already have applied it.
     * </p>
     *
     * @param outboxId the outbox row's id, as given in the path
     * @param body     JSON {@code {"reason": "...", "acknowledge_duplicate_risk": true|false (optional)}}
     * @return the row after the call
     */
    JsonNode reprocess(String outboxId, byte[] body);

    /**
     * <p>
     * Records that the version sent for an UNCONFIRMED row was verified in SimpleApp: the row becomes SUCCESS, or PENDING when a
     * newer version is still waiting to be sent.
     * </p>
     *
     * @param outboxId the outbox row's id, as given in the path
     * @param body     JSON {@code {"reason": "...", "delivered_version": 4}}
     * @return the row after the call
     */
    JsonNode confirmDelivered(String outboxId, byte[] body);

    /**
     * <p>
     * One page of a bulk reprocess, e.g. every row a SimpleApp outage parked: simple-app-service releases each selected row
     * on its own (revalidated and audited with this operator as the actor; a refusal affects only that row). UNCONFIRMED rows
     * need {@code acknowledge_duplicate_risk: true}. Repeat with {@code after_outbox_id} = the answer's {@code last_outbox_id}
     * while {@code more} is true.
     * </p>
     *
     * @param body JSON {@code {"status": "UNCONFIRMED", "reason": "...", "error_prefix": "...", "parked_from": "...",
     *             "parked_to": "...", "after_outbox_id": 0, "limit": 50, "acknowledge_duplicate_risk": true}}; only status and
     *             reason are required
     * @return {@code {"requeued": n, "refused": n, "last_outbox_id": id, "more": true|false}}
     */
    JsonNode bulkReprocess(byte[] body);
}
