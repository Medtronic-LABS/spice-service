package com.mdtlabs.coreplatform.spiceservice.patienttransfer.service;


import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientTransferRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * <p>
 * This class is a service class to perform operation on PatientTransfer
 * operations.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on Oct 07, 2024
 */
public interface PatientTransferService {
    /**
     * <p>
     * Creates patient transfer
     * </p>
     *
     * @param patientTransferDto
     * @return Success response
     */
    void createPatientTransfer(PatientTransferRequestDTO patientTransferDto);

    /**
     * <p>
     * Validates patient transfer.
     * </p>
     *
     * @param requestDTO
     * @return Success response
     */
    Map<String, String> validatePatientTransfer(RequestDTO requestDTO);

}
