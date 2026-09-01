package com.mdtlabs.coreplatform.spiceservice.ncdfollowup.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.NcdFollowUpResponseDTO;

/**
 * <p>
 * This interface is a service to perform the combined NCD follow-up operation:
 * register/enroll a patient and optionally record one or more follow-up visits
 * in a single call.
 * </p>
 */
public interface NcdFollowUpService {

    /**
     * Registers/enrolls the patient and records each optional
     * {@code medicalReviews[]} entry as a visit + medical review against that
     * patient.
     * <p>
     * Not atomic: after a successful register/enroll the response always
     * includes {@code id}/{@code patientId}. Per-entry visit/review failures
     * are returned on that entry's {@code error} rather than aborting the call.
     * </p>
     *
     * @param request the combined patient + follow-up visit payload.
     * @return the resolved patient ids, status and per-entry visit/review references.
     */
    NcdFollowUpResponseDTO createNcdFollowUp(NcdFollowUpRequestDTO request);

}
