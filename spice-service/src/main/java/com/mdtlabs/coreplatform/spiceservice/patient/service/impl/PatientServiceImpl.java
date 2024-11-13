package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final FollowUpService followUpService;

    private final CallRegisterRepository callRegisterRepository;

    public PatientServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, AdminServiceApiInterface adminServiceApiInterface, FollowUpService followUpService, CallRegisterRepository callRegisterRepository) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.followUpService = followUpService;
        this.callRegisterRepository = callRegisterRepository;
    }

    /**
     * search a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return success response of patientDTO Entity
     */
    @Override
    public Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO) {
        if (Objects.isNull(patientRequestDTO.getDistrictId())) {
            throw new SpiceValidation(1007);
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
        if(Constants.AFRICA.equalsIgnoreCase(patientRequestDTO.getRequestFrom())){
            return fhirServiceApiInterface.getPatientNcdList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
        }
        List<Long> villageIds = adminServiceApiInterface.getFacilityVillagesByTenantId(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), UserSelectedTenantContextHolder.get());
        patientRequestDTO.setVillageIds(villageIds);
        return fhirServiceApiInterface.getPatientList(CommonUtil.getAuthToken(), CommonUtil.getClient(), patientRequestDTO);
    }

    /**
     * To get patient list
     *
     * @param requestDTO
     * @return The method is returning a PatientRequestDTO object.
     */
    @Override
    public List<PatientDTO> getPatientList(RequestDTO requestDTO) {
        List<PatientDTO> patientList = new ArrayList<>();
        List<PatientDTO> patientResponseList;
        int skip = Constants.OFFLINE_RESOURCE_LIST_SKIP;
        int limit = Constants.OFFLINE_RESOURCE_LIST_LIMIT;
        do {
            requestDTO.setSkip(skip);
            requestDTO.setLimit(limit);
            patientResponseList = fhirServiceApiInterface.getPatientList(CommonUtil.getAuthToken(),
                    CommonUtil.getClient(), requestDTO);
            patientList.addAll(patientResponseList);
            skip += limit;
        } while (!patientResponseList.isEmpty());
        return patientList;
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
        ReferralDetailsDTO referralResponse = fhirServiceApiInterface.createReferralTicket(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), referralTicketDTO);
        createReferralFollowUp(referralTicketDTO);
        return referralResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String createPatientByPatientId(RequestDTO request) {
        return fhirServiceApiInterface.createPatientByPatientId(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    public EnrollmentResponseDTO updatePatient(EnrollmentRequestDTO enrollmentRequestDto){
        return fhirServiceApiInterface.updatePatient(CommonUtil.getAuthToken(), CommonUtil.getClient(), enrollmentRequestDto);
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
    @Override
    public ConfirmDiagnosisDTO getPatientDiagnosisDetails(RequestDTO request) {
        return fhirServiceApiInterface.getPatientDiagnosisDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }


    /**
     * {@inheritDoc}
     */
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request) {
        Set<PregnancyInfo> pregnancyInfoList = new HashSet<>();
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
        return pregnancyInfoList.stream().toList();
    }

    /**
     * Create Referral followup
     *
     * @param referralDetailsDTO - Referral details object
     */
    private void createReferralFollowUp(ReferralDetailsDTO referralDetailsDTO) {
        if (referralDetailsDTO.isReferred()) {
            closeFollowUps(referralDetailsDTO, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                    List.of(AppointmentType.REFERRED));
            if (Constants.ICCM.equals(referralDetailsDTO.getCategory())) {
                closeFollowUps(referralDetailsDTO, List.of(Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW));
            } else if (Constants.RMNCH.equals(referralDetailsDTO.getCategory())) {
                closeFollowUps(referralDetailsDTO, List.of(Constants.RMNCH, Constants.ICCM, Constants.CHILDHOOD_VISIT),
                        List.of(AppointmentType.MEDICAL_REVIEW));
            }
            createFollowUp(referralDetailsDTO);
        }
    }

    /**
     * Close followups
     *
     * @param referralDetailsDTO - referralDetailsDTO object
     * @param referralTicketTypes - referral ticket types
     * @param appointmentTypes   - appointment types
     */
    private void closeFollowUps(ReferralDetailsDTO referralDetailsDTO, List<String> referralTicketTypes,
                                List<AppointmentType> appointmentTypes) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                referralDetailsDTO.getMemberId(), referralTicketTypes, appointmentTypes, Boolean.FALSE);
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEDICAL_REVIEW);
            callRegisterRepository.save(callRegister);
        });
    }

    /**
     * Create followup
     *
     * @param referralDetailsDTO - Referral details object
     */
    private void createFollowUp(ReferralDetailsDTO referralDetailsDTO) {
        FollowUpDTO followUpDTO = constructReferralFollowUpDetails(referralDetailsDTO);
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Construct Referral followup details
     *
     * @param referralDetailsDTO - Referral details object
     * @return FollowUpDTO
     */
    private FollowUpDTO constructReferralFollowUpDetails(ReferralDetailsDTO referralDetailsDTO) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(referralDetailsDTO.getPatientId());
        followUpDTO.setEncounterType(referralDetailsDTO.getCategory());
        followUpDTO.setReason(referralDetailsDTO.getReferredReason());
        followUpDTO.setReferredSiteId(referralDetailsDTO.getReferredSiteId());
        followUpDTO.setEncounterName(referralDetailsDTO.getAssessmentName());
        followUpDTO.setPatientStatus(Constants.REFERRED);
        followUpDTO.setHouseholdId(referralDetailsDTO.getHouseholdId());
        followUpDTO.setEncounterDate(referralDetailsDTO.getProvenance().getModifiedDate());
        followUpDTO.setMemberId(referralDetailsDTO.getMemberId());
        followUpDTO.setType(AppointmentType.REFERRED);
        followUpDTO.setEncounterId(referralDetailsDTO.getEncounterId());
        followUpDTO.setVillageId(referralDetailsDTO.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.MEDICAL_REVIEW);
        followUpDTO.setProvenance(referralDetailsDTO.getProvenance());
        return followUpDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> searchPatients(PatientRequestDTO requestDTO) {
        if (Objects.nonNull(requestDTO.getType())) {
            if ((Constants.ASSESSMENT.equalsIgnoreCase(requestDTO.getType())
                    || Constants.MY_PATIENTS.equalsIgnoreCase(requestDTO.getType()))
                    && Objects.nonNull(requestDTO.getTenantId())) {
                List<HealthFacilityDTO> healthFacilities = adminServiceApiInterface.getAllHealthFacilitiesByTenantId(
                        CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO.getTenantId());
                requestDTO.setSiteId(healthFacilities.stream().map(HealthFacilityDTO::getFhirId).collect(
                        Collectors.joining(Constants.COMMA)));
            }
        }
        return  fhirServiceApiInterface.searchPatients(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    public PatientDetailsDTO searchPatientDetails(PatientDTO patientDTO) {
        return  fhirServiceApiInterface.searchPatientDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), patientDTO);
    }

    /**
     * {@inheritDoc}
     */
    public PregnancyDetailsDTO createPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO) {
        Logger.logInfo(("To create pregnancy details for patient related person fhir id - ")
                .concat(pregnancyDetailsDTO.getMemberReference()));
        if (Objects.isNull(pregnancyDetailsDTO.getMemberReference())) {
            throw new BadRequestException(3000);
        }
        pregnancyDetailsDTO = fhirServiceApiInterface.createPregnancyDetails(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), pregnancyDetailsDTO);
        return pregnancyDetailsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PregnancyDetailsDTO getPregnancyDetails(RequestDTO requestData) {
        Logger.logInfo("To create pregnancy details for patient related person fhir id - "
                .concat(requestData.getId()));
        if (Objects.isNull(requestData.getId())) {
            throw new BadRequestException(3000);
        }
        return fhirServiceApiInterface.getPregnancyDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestData);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deletePatientByPatientId(RequestDTO requestData) {
        Logger.logInfo(("To delete patient details for patient fhir id - ")
                .concat(requestData.getPatientId()));
        if (Objects.isNull(requestData.getPatientId())) {
            throw new BadRequestException(3000);
        }
        fhirServiceApiInterface.deletePatientByPatientId(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestData);
        removeFollowUps(requestData);
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public Boolean updatePregnancyANCRisk(PregnancyDetailsDTO pregnancyDetailsDTO) {
        return fhirServiceApiInterface.updatePregnancyANCRisk(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                pregnancyDetailsDTO);
    }

    /**
     * {@inheritDoc}
     */
    public void updateReferredSite(ScreeningLogRequestDTO requestDTO) {
        fhirServiceApiInterface.updateReferredSite(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                requestDTO);
    }

    /**
     * This function removes the call registers associated with the patient.
     *
     * @param requestDTO the request containing the member id.
     */
    private void removeFollowUps(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getMemberId())) {
            throw new BadRequestException(3000);
        }
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndIsDeletedFalse(
                requestDTO.getMemberId());
        callRegisters.forEach(callRegister -> {
            callRegister.setDeleted(Boolean.TRUE);
            callRegister.setActive(Boolean.FALSE);
        });
        callRegisterRepository.saveAll(callRegisters);
    }
}
