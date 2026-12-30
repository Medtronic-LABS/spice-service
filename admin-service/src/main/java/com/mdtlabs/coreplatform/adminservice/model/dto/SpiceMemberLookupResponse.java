package com.mdtlabs.coreplatform.adminservice.model.dto;

import java.util.Map;
import java.util.Set;

/**
 * <p>
 * fhir-mapper's answer to a member lookup: the requested members that exist in the district (one that is deleted or in
 * another district is absent) and the national ids of their Patients.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
public record SpiceMemberLookupResponse(Map<String, Member> members, Map<String, Set<String>> nationalIdsByPatientId) {

    /**
     * One UHIS member.
     *
     * @param baseEntityIds every {@code base-entity-id} it carries
     * @param patientIds    the Patients that link to it, without inactive ones
     */
    public record Member(boolean active, Set<String> baseEntityIds, Set<String> patientIds) {
    }
}
