package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppBackfillConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppBackfillRunResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppBackfillService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;

/**
 * <p>
 * District backfill API (nginx: {@code /admin-service/simpleapp-integration/backfills}). The district, batch size, batch limit
 * and reason are in the JSON request body; the resource types come from {@code SIMPLEAPP_BACKFILL_RESOURCE_TYPES}.
 * </p>
 * <ul>
 *   <li>{@code POST /simpleapp-integration/backfills}: request a backfill of one district → 202, run REQUESTED</li>
 *   <li>{@code GET /simpleapp-integration/backfills/{runId}}: status and counters of a run</li>
 *   <li>{@code GET /simpleapp-integration/backfills?partition_id=&limit=}: the newest runs</li>
 * </ul>
 * <p>
 * Security: {@code api_role_permission} (SUPER_ADMIN, user-service {@code V2026_12_01_001}) plus an explicit SUPER_ADMIN check in
 * the service.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
@RestController
@RequestMapping(SimpleAppBackfillConstants.BASE_PATH)
public class SimpleAppBackfillController {

    private final SimpleAppBackfillService backfillService;
    private final int maxRequestBytes;

    public SimpleAppBackfillController(SimpleAppBackfillService backfillService,
            @Value(SimpleAppSpiceLinkConstants.PROP_MAX_REQUEST_BYTES) int maxRequestBytes) {
        this.backfillService = backfillService;
        this.maxRequestBytes = maxRequestBytes;
    }

    @PostMapping
    public ResponseEntity<SimpleAppBackfillRunResponse> request(HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.status(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON)
                .body(backfillService.request(SimpleAppRequestBodies.readJson(request, maxRequestBytes)));
    }

    @GetMapping(SimpleAppBackfillConstants.RUN_PATH)
    public ResponseEntity<SimpleAppBackfillRunResponse> getRun(@PathVariable(SimpleAppBackfillConstants.PATH_RUN_ID) String runId) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(backfillService.getRun(runId));
    }

    @GetMapping
    public ResponseEntity<List<SimpleAppBackfillRunResponse>> listRuns(
            @RequestParam(name = SimpleAppBackfillConstants.PARAM_PARTITION_ID, required = false) String partitionId,
            @RequestParam(name = SimpleAppBackfillConstants.PARAM_LIMIT, required = false) Integer limit) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(backfillService.listRuns(partitionId, limit));
    }
}
