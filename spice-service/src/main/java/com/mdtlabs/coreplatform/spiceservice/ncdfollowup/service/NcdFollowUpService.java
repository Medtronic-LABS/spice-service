package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;

/**
 * <p>
 * This interface is a service to perform the combined NCD follow-up operation:
 * register/enroll a patient and record one or more follow-up visits in a
 * single call.
 * </p>
 */
public interface NcdFollowUpService {

    /**
     * Registers/enrolls the patient and records each {@code medicalReviews[]}
     * entry as a visit + medical review against that patient.
     *
     * @param request the combined patient + follow-up visit payload.
     * @return the resolved patient ids, status and per-entry visit/review references.
     */
    NcdFollowUpResponseDTO createNcdFollowUp(NcdFollowUpRequestDTO request);

}
