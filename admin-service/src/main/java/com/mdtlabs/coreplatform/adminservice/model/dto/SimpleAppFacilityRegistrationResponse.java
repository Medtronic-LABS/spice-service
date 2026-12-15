package com.mdtlabs.coreplatform.adminservice.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * <p>
 * The SimpleApp registration of one UHIS health facility. {@code synchronised} is true when the facility has an active
 * (VALIDATED / CORRECTED) mapping, i.e. its patients and readings are sent to SimpleApp. {@code simpleapp_registration_status}
 * is the stored registration status (FAILURE, SUCCESS), absent for a facility that was never tracked
 * (created before the status existed, or mapped through a SPICE facility upload). {@code changed} is only set in the answer
 * to a registration: false when the facility already had exactly that registration.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 01, 2026
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SimpleAppFacilityRegistrationResponse(
        @JsonProperty("uhis_organization_id") String uhisOrganizationId,
        @JsonProperty("health_facility_id") long healthFacilityId,
        @JsonProperty("facility_name") String facilityName,
        @JsonProperty("district_code") String districtCode,
        @JsonProperty("simpleapp_registration_status") String registrationStatus,
        @JsonProperty("mapping_status") String mappingStatus,
        @JsonProperty("simpleapp_facility_id") String simpleAppFacilityId,
        @JsonProperty("synchronised") boolean synchronised,
        @JsonProperty("registered_by") String registeredBy,
        @JsonProperty("registration_reason") String registrationReason,
        @JsonProperty("registered_at") String registeredAt,
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("error_message") String errorMessage,
        @JsonProperty("next_step") String nextStep,
        @JsonProperty("changed") Boolean changed) {
}
