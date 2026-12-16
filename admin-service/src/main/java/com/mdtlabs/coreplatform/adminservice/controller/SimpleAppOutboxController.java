package com.mdtlabs.coreplatform.adminservice.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppOutboxConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppOutboxService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;

/**
 * <p>
 * Controlled manual reprocessing of the SimpleApp outbox (UHIS-3105; nginx: {@code /admin-service/simpleapp-integration/outbox/...}).
 * simple-app-service applies every rule and writes the audit; the authenticated SUPER_ADMIN is recorded as the actor.
 * </p>
 * <ul>
 *   <li>{@code GET /simpleapp-integration/outbox/{outboxId}}: the row (status, {@code resource_version}, the version in doubt
 *       {@code dispatched_version}, retries, last error)</li>
 *   <li>{@code POST /simpleapp-integration/outbox/sync-status} with {@code {resource_type, resource_id, partition_id,
 *       parent_patient_id, resource_category, status, limit, after_outbox_id}}, all optional: read only, a page of records with whether each was SENT to SimpleApp, REJECTED, BLOCKED
 *       (and why), ...; nothing matching is answered 200 with {@code found: false}, not an error</li>
 *   <li>{@code POST /simpleapp-integration/outbox/{outboxId}/reprocess} with {@code {reason, acknowledge_duplicate_risk}}: queue a
 *       parked row again; an UNCONFIRMED row needs {@code acknowledge_duplicate_risk: true}</li>
 *   <li>{@code POST /simpleapp-integration/outbox/{outboxId}/confirm-delivered} with {@code {reason, delivered_version}}: the version
 *       of an UNCONFIRMED row was verified in SimpleApp</li>
 *   <li>{@code POST /simpleapp-integration/outbox/bulk-reprocess} with {@code {status, reason, error_prefix, parked_from, parked_to,
 *       after_outbox_id, limit, acknowledge_duplicate_risk}}: one page (at most 100) of parked rows queued again, e.g. after a
 *       SimpleApp outage; repeat with {@code after_outbox_id = last_outbox_id} while {@code more}</li>
 * </ul>
 * <p>
 * Security: {@code api_role_permission} (SUPER_ADMIN, user-service {@code V2026_12_07_001}) plus an explicit SUPER_ADMIN check in
 * the service.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 07, 2026
 */
@RestController
@RequestMapping(SimpleAppOutboxConstants.BASE_PATH)
public class SimpleAppOutboxController {

    private final SimpleAppOutboxService outboxService;

    public SimpleAppOutboxController(SimpleAppOutboxService outboxService) {
        this.outboxService = outboxService;
    }

    @GetMapping(SimpleAppOutboxConstants.ROW_PATH)
    public ResponseEntity<JsonNode> get(@PathVariable(SimpleAppOutboxConstants.PATH_OUTBOX_ID) String outboxId) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(outboxService.get(outboxId));
    }

    @PostMapping(SimpleAppOutboxConstants.SYNC_STATUS_PATH)
    public ResponseEntity<JsonNode> syncStatus(HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(outboxService.syncStatus(
                SimpleAppRequestBodies.readJson(request, SimpleAppOutboxConstants.MAX_REQUEST_BYTES)));
    }

    @PostMapping(SimpleAppOutboxConstants.REPROCESS_PATH)
    public ResponseEntity<JsonNode> reprocess(@PathVariable(SimpleAppOutboxConstants.PATH_OUTBOX_ID) String outboxId,
            HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(outboxService.reprocess(outboxId,
                SimpleAppRequestBodies.readJson(request, SimpleAppOutboxConstants.MAX_REQUEST_BYTES)));
    }

    @PostMapping(SimpleAppOutboxConstants.CONFIRM_DELIVERED_PATH)
    public ResponseEntity<JsonNode> confirmDelivered(@PathVariable(SimpleAppOutboxConstants.PATH_OUTBOX_ID) String outboxId,
            HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(outboxService.confirmDelivered(outboxId,
                SimpleAppRequestBodies.readJson(request, SimpleAppOutboxConstants.MAX_REQUEST_BYTES)));
    }

    @PostMapping(SimpleAppOutboxConstants.BULK_REPROCESS_PATH)
    public ResponseEntity<JsonNode> bulkReprocess(HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(outboxService.bulkReprocess(
                SimpleAppRequestBodies.readJson(request, SimpleAppOutboxConstants.MAX_REQUEST_BYTES)));
    }
}
