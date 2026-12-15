package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppFacilityRegistrationResponse;

/**
 * <p>
 * The manual SimpleApp registration of UHIS health facilities. SimpleApp has no facility API: a facility is created in
 * SimpleApp's dashboard by hand. This service records that step on the facility identity map so fhir-server can map the
 * facility (VALIDATED) and send its patients.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
public interface SimpleAppFacilityRegistrationService {

    /**
     * Adds the facility's pending FAILURE row once the current transaction has committed (immediately when there is
     * none). Best effort: a failure is logged and never fails the facility creation; the registration API works without the
     * row. Does nothing for a facility without a FHIR Organization id.
     *
     * @param fhirId the health facility's FHIR Organization id
     */
    void recordCreatedInUhis(String fhirId);

    /**
     * Records that the facility was created in SimpleApp under {@code simpleapp_facility_id} (JSON body
     * {@code {simpleapp_facility_id, reason}}). SUPER_ADMIN only.
     */
    SimpleAppFacilityRegistrationResponse register(String fhirId, byte[] body);

    /** The facility's SimpleApp registration as it stands. SUPER_ADMIN only. */
    SimpleAppFacilityRegistrationResponse get(String fhirId);
}
