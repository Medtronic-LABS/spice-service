package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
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

    @Autowired
    private AdminServiceApiInterface adminServiceApiInterface;

    /**
     * search a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return success response of patientDTO Entity
     */
    @Override
    public Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO) {
        if(Objects.isNull(patientRequestDTO.getDistrictId())) {
            throw new SpiceValidation(1006);
        }
        List<VillageDTO> villages = adminServiceApiInterface.getVillageByDistrict(CommonUtil.getAuthToken(), CommonUtil.getClient(), 
                Map.of(Constants.DISTRICT_ID, patientRequestDTO.getDistrictId()));
        patientRequestDTO.setVillageIds(villages.stream().map(VillageDTO::getId).toList());
        return fhirServiceApiInterface.searchPatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }

    /**
     * Get Patient details
     *
     * @param patientDTO
     * @return PatientRequest Object
     */
    @Override
    public PatientDetailsDTO getPatientDetails(PatientDTO patientDTO) {
        return fhirServiceApiInterface.getPatientDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientDTO);
    }

    /**
     * Get a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @Override
    public Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO) {
        if (Objects.isNull(patientRequestDTO.getVillageIds())) {
            throw new SpiceValidation(1008);
        }
        return fhirServiceApiInterface.getPatientList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> getPatientStatus(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getPatientStatus(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean updateStatusOfServiceRequest(RequestDTO requestDTO) {
        fhirServiceApiInterface.updatePatientStatus(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
        return Boolean.TRUE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReferralTicketDTO> getReferralTickets(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getReferralTickets(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO) {
        return fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(), CommonUtil.getClient(), referralTicketDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createDiagnosis(DiagnosisDTO diagnosis) {
        fhirServiceApiInterface.updatePatientDiagnosis(CommonUtil.getAuthToken(), CommonUtil.getClient(), diagnosis);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DiseaseDTO> getPatientDiagnosis(RequestDTO request) {
        return fhirServiceApiInterface.getPatientDiagnosis(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }


    /**
     * {@inheritDoc}
     */
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request) {
        List<PregnancyInfo> pregnancyInfoList = new ArrayList<>();
        List<PregnancyInfo> pregnancyInfoResponseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            request.setSkip(skip);
            request.setLimit(limit);
            pregnancyInfoResponseList = fhirServiceApiInterface.getPregnancyInfoByVillages(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
            pregnancyInfoList.addAll(pregnancyInfoResponseList);
            skip += limit;
        } while (!pregnancyInfoResponseList.isEmpty());
        return pregnancyInfoList;
    }

}
