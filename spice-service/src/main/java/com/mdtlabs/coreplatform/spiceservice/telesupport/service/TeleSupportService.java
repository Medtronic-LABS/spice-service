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
     * @param upazilaId      Upazila the TeleCounsellor is working in; optional. When sent, the record is read
     *                       only from that Upazila's district FHIR partition; when null, the legacy
     *                       cross-partition ({@code _ALL}) search is used
     * @return aggregated patient record
     */
    TeleSupportPatientRecordDTO getPatientRecord(Long patientTrackId, String followUpType, Long upazilaId);
}
