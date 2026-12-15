package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

/**
 * <p>
 * Request to fhir-mapper's live-Organization lookup: Organization logical ids (no {@code Organization/} prefix).
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public record SpiceOrganizationLookupRequest(List<String> organizationIds) {
}
