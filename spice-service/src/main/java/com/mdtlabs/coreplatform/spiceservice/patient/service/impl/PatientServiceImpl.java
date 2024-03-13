package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import java.util.List;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@Service
public class PatientServiceImpl implements PatientService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Override
    public List<PatientDTO> searchPatient(PatientRequestDTO patientRequestDTO) {
        return fhirServiceApiInterface.searchPatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }

    /**
     * Get a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @Override
    public PatientDTO getPatientList(PatientRequestDTO patientRequestDTO) {
        return fhirServiceApiInterface.getPatientList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }
}
