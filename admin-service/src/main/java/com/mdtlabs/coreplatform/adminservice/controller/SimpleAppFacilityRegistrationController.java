package com.mdtlabs.coreplatform.adminservice.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppFacilityRegistrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppFacilityRegistrationResponse;
import com.mdtlabs.coreplatform.adminservice.service.SimpleAppFacilityRegistrationService;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppRequestBodies;
import com.mdtlabs.coreplatform.adminservice.util.SimpleAppOperatorAccess;

/**
 * <p>
 * Manual SimpleApp registration of a UHIS health facility (nginx: {@code /admin-service/simpleapp-integration/...}).
 * </p>
 * <ul>
 *   <li>{@code PUT /simpleapp-integration/facilities/{fhirId}/simpleapp-registration} with {@code {simpleapp_facility_id, reason}}:
 *       the facility was created in SimpleApp's dashboard under that id → 202; fhir-server then maps it (VALIDATED) and sends the
 *       patients waiting on it</li>
 *   <li>{@code GET /simpleapp-integration/facilities/{fhirId}/simpleapp-registration}: the facility's registration status</li>
 * </ul>
 * <p>
 * Security: {@code api_role_permission} (SUPER_ADMIN, user-service {@code V2026_12_01_001}) plus an explicit SUPER_ADMIN check in
 * the service.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
@RestController
@RequestMapping(SimpleAppFacilityRegistrationConstants.BASE_PATH)
public class SimpleAppFacilityRegistrationController {

    private final SimpleAppFacilityRegistrationService registrationService;
    private final int maxRequestBytes;

    public SimpleAppFacilityRegistrationController(SimpleAppFacilityRegistrationService registrationService,
            @Value(SimpleAppSpiceLinkConstants.PROP_MAX_REQUEST_BYTES) int maxRequestBytes) {
        this.registrationService = registrationService;
        this.maxRequestBytes = maxRequestBytes;
    }

    @PutMapping(SimpleAppFacilityRegistrationConstants.REGISTRATION_PATH)
    public ResponseEntity<SimpleAppFacilityRegistrationResponse> register(
            @PathVariable(SimpleAppFacilityRegistrationConstants.PATH_FHIR_ID) String fhirId, HttpServletRequest request) {
        // Refused before the body is read: a non-SUPER_ADMIN token must not make the service buffer up to the body limit.
        SimpleAppOperatorAccess.requireSuperAdmin(SimpleAppSpiceLinkConstants.MAX_ACTOR_LENGTH);
        return ResponseEntity.status(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON)
                .body(registrationService.register(fhirId, SimpleAppRequestBodies.readJson(request, maxRequestBytes)));
    }

    @GetMapping(SimpleAppFacilityRegistrationConstants.REGISTRATION_PATH)
    public ResponseEntity<SimpleAppFacilityRegistrationResponse> get(
            @PathVariable(SimpleAppFacilityRegistrationConstants.PATH_FHIR_ID) String fhirId) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(registrationService.get(fhirId));
    }
}
