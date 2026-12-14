package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.Map;
import java.util.Set;

/**
 * <p>
 * fhir-mapper's answer to a SPICE patient lookup: every UHIS Patient id per SPICE patient id (absent when none) and the
 * national ids of those Patients.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public record SpicePatientLookupResponse(Map<String, Set<String>> patientIdsByBaseEntityId,
        Map<String, Set<String>> nationalIdsByPatientId) {
}
