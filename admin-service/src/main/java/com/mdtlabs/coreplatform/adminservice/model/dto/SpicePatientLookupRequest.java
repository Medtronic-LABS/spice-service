package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

/**
 * <p>
 * Request to fhir-mapper's SPICE patient lookup: the district code (its FHIR partition) and SPICE patient ids, which are
 * the {@code base-entity-id} of a UHIS member.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public record SpicePatientLookupRequest(String districtCode, List<String> baseEntityIds) {
}
