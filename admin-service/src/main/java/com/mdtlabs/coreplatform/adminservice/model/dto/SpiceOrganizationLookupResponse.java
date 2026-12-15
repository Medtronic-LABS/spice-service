package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.Set;

/**
 * <p>
 * fhir-mapper's answer to a live-Organization lookup: the requested ids the FHIR server still serves.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public record SpiceOrganizationLookupResponse(Set<String> liveOrganizationIds) {
}
