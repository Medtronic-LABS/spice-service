package com.mdtlabs.coreplatform.spiceservice.telesupport.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportPatientRecordDTO;

/**
 * Service for Tele Support patient record aggregation.
 */
public interface TeleSupportService {

    /**
     * Builds the full Tele Support patient record for the given track id.
     *
     * @param patientTrackId RelatedPerson FHIR id from the follow-up list ({@code FollowUpListDTO.id})
     * @return aggregated patient record
     */
    TeleSupportPatientRecordDTO getPatientRecord(Long patientTrackId);
}
