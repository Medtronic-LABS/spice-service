package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.List;

/**
 * <p>
 * Request to fhir-mapper's member lookup: the district code (its FHIR partition) and UHIS member (RelatedPerson) ids.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
public record SpiceMemberLookupRequest(String districtCode, List<String> memberIds) {
}
