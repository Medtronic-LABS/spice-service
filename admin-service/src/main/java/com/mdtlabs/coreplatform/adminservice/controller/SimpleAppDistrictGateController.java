package com.mdtlabs.coreplatform.adminservice.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppDistrictGateConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppDistrictGateResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppDistrictGateService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;

/**
 * <p>
 * The SimpleApp district gate API (reached through nginx as {@code /admin-service/simpleapp-integration/district-gates/...}):
 * opens (LIVE) or closes (HOLD) a district for the SimpleApp synchronisation and sets its migration cutoff (the SPICE export
 * time: clinical records created at or before it are history and never sent). A district is keyed by its FHIR partition id,
 * which is its district code (e.g. 47 = KHULNA). Going LIVE releases the outbox rows the closed gate had parked; setting the
 * cutoff releases the rows held because the district had none.
 * </p>
 * <p>
 * Security: access is controlled by the {@code api_role_permission} table (service {@code ADMIN_SERVICE}); user-service's
 * {@code V2026_12_01_001__ADD_SIMPLEAPP_INTEGRATION_API_PERMISSIONS.sql} grants these paths to SUPER_ADMIN. The
 * authenticated user is recorded as the actor.
 * </p>
 * <ul>
 *   <li>PUT /simpleapp-integration/district-gates/{partitionId} — body {@code {"mode": "LIVE"|"HOLD", "migration_cutoff":
 *       "2026-06-17T23:59:59Z", "reason": "...", "district_code": "..." (optional)}}: mode, cutoff or both</li>
 *   <li>POST /simpleapp-integration/district-gates — body {@code {"partition_id": 47, "mode": ..., "migration_cutoff": ...
 *       (optional), "reason": ...}}: creates the gate of a district that has none (409 when it has one)</li>
 *   <li>GET /simpleapp-integration/district-gates — every district with a gate or a cutoff</li>
 * </ul>
 *
 * @author UHIS Team
 * @since Nov 24, 2026
 */
@RestController
@RequestMapping(SimpleAppDistrictGateConstants.BASE_PATH)
public class SimpleAppDistrictGateController {

    private final SimpleAppDistrictGateService districtGateService;

    public SimpleAppDistrictGateController(SimpleAppDistrictGateService districtGateService) {
        this.districtGateService = districtGateService;
    }

    /**
     * <p>
     * Creates or changes the gate and/or the migration cutoff of one district.
     * </p>
     *
     * @param partitionId the district's code (its FHIR partition id)
     * @return the gate after the call, with {@code changed} and {@code released_rows}
     */
    @PutMapping(SimpleAppDistrictGateConstants.GATE_PATH)
    public ResponseEntity<SimpleAppDistrictGateResponse> setGate(
            @PathVariable(SimpleAppDistrictGateConstants.PATH_PARTITION_ID) String partitionId, HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppDistrictGateConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(districtGateService.setGate(partitionId, readJsonBody(request)));
    }

    /**
     * <p>
     * Creates the gate of a district that has none yet; 409 {@code GATE_EXISTS} when it already has one (use PUT).
     * </p>
     *
     * @return 201 with the created gate and {@code released_rows}
     */
    @PostMapping
    public ResponseEntity<SimpleAppDistrictGateResponse> createGate(HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppDistrictGateConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.status(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                .body(districtGateService.createGate(readJsonBody(request)));
    }

    /**
     * @return every district with a gate or a cutoff
     */
    @GetMapping
    public ResponseEntity<List<SimpleAppDistrictGateResponse>> getGates() {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(districtGateService.getGates());
    }

    /** Reads at most {@link SimpleAppDistrictGateConstants#MAX_REQUEST_BYTES} of a JSON body (checked here for one error shape). */
    private static byte[] readJsonBody(HttpServletRequest request) {
        if (!isJson(request.getContentType())) {
            throw new SimpleAppIntegrationException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE,
                    "The request must be sent as " + MediaType.APPLICATION_JSON_VALUE);
        }
        if (request.getContentLengthLong() > SimpleAppDistrictGateConstants.MAX_REQUEST_BYTES) {
            throw tooLarge();
        }
        try {
            byte[] body = request.getInputStream().readNBytes(SimpleAppDistrictGateConstants.MAX_REQUEST_BYTES + 1);
            if (body.length > SimpleAppDistrictGateConstants.MAX_REQUEST_BYTES) {
                throw tooLarge();
            }
            return body;
        } catch (IOException _) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST,
                    "The request body could not be read");
        }
    }

    private static boolean isJson(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            return MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(contentType));
        } catch (InvalidMediaTypeException _) {
            return false;
        }
    }

    private static SimpleAppIntegrationException tooLarge() {
        return new SimpleAppIntegrationException(HttpStatus.PAYLOAD_TOO_LARGE, SimpleAppIntegrationConstants.ERR_BODY_TOO_LARGE,
                "The request body is larger than " + SimpleAppDistrictGateConstants.MAX_REQUEST_BYTES + " bytes");
    }
}
