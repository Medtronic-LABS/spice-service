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
     * @param followUpType   list category that opened this record ({@code SCREENED}, {@code OVERDUE},
     *                       {@code MISSED_VISIT}, {@code LTF}, {@code REFERRED}); may be null
     * @return aggregated patient record
     */
    TeleSupportPatientRecordDTO getPatientRecord(Long patientTrackId, String followUpType);
}
