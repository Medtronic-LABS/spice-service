package com.mdtlabs.coreplatform.spiceservice.patient.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientStatus;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.patient.repository.PatientStatusRepository;
import com.mdtlabs.coreplatform.spiceservice.patient.service.PatientStatusService;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PatientStatusServiceImpl implements PatientStatusService {

    private final PatientStatusRepository patientStatusRepository;

    private final FhirServiceApiInterface fhirServiceApiInterface;

    public PatientStatusServiceImpl(PatientStatusRepository patientStatusRepository,
                                    FhirServiceApiInterface fhirServiceApiInterface) {
        this.patientStatusRepository = patientStatusRepository;
        this.fhirServiceApiInterface = fhirServiceApiInterface;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void savePatientStatus(PatientStatusRequestDTO patientStatusRequest) {
        PatientStatus patientStatus = patientStatusRepository.findByMemberIdAndEncounterNameAndIsActiveTrueAndIsDeletedFalse(
                patientStatusRequest.getMemberId(), patientStatusRequest.getEncounterName());
        if (Objects.isNull(patientStatus)) {
            patientStatus = new PatientStatus();
            patientStatus.setEncounterType(patientStatusRequest.getEncounterType());
            patientStatus.setEncounterName(patientStatusRequest.getEncounterName());
            patientStatus.setMemberId(patientStatusRequest.getMemberId());
            patientStatus.setPatientId(patientStatusRequest.getPatientId());
            patientStatus.setType(patientStatusRequest.getType());
        }
        if (Objects.nonNull(patientStatusRequest.getReferredReason())) {
            patientStatus.getReferredReasons().add(patientStatusRequest.getReferredReason());
        }
        patientStatus.setPatientStatus(patientStatusRequest.getPatientStatus());
        patientStatus.setCreatedBy(patientStatusRequest.getProvenance().getSpiceUserId());
        patientStatus.setUpdatedBy(patientStatusRequest.getProvenance().getSpiceUserId());
        patientStatusRepository.save(patientStatus);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Object> getPatientStatus(RequestDTO requestDTO) {
        List<String> status = new ArrayList<>();
        Map<String, String> patientStatusMap = new HashMap<>();
        String pregnancyStatus = fhirServiceApiInterface.getPregnancyStatus(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
        if(StringUtil.isNotBlank(pregnancyStatus)){
            status.add(pregnancyStatus);
        }
        List<PatientStatus> patientStatusList = patientStatusRepository.findByMemberIdAndIsActiveTrueAndIsDeletedFalseOrderByUpdatedAtDesc(requestDTO.getMemberId());
        patientStatusList.stream().filter(patientStatusData -> !Constants.RECOVERED.equals(patientStatusData.getPatientStatus()))
                .forEach(patientStatusData -> {
                    String encounterType = Constants.OS_LIST.contains(patientStatusData.getEncounterName()) ? Constants.OS :
                            patientStatusData.getEncounterType();
                    String key = Constants.PATIENT_STATUS_MAPPING.getOrDefault(encounterType, null);
                    if(Objects.nonNull(key)){
                        patientStatusMap.computeIfAbsent(key, k ->
                                Constants.PATIENT_STATUS_DISPLAY_NAME.getOrDefault(patientStatusData.getPatientStatus(), Constants.EMPTY));
                    }
                });
        Constants.ORDERED_PATIENT_STATUS.forEach(orderedStatus -> {
            String patientStatus = patientStatusMap.get(orderedStatus);
            if(Objects.nonNull(patientStatus)){
                status.add(patientStatus.concat(Constants.EMPTY_SPACE).concat(Constants.LEFT_PARENTHESIS).
                        concat(orderedStatus).concat(Constants.RIGHT_PARENTHESIS));
            }
        });
        return Map.of(Constants.STATUS, String.join(Constants.COMMA.concat(Constants.EMPTY_SPACE), status));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void closePatientStatus(String memberId, Long userId, List<String> encounterTypes, List<String> patientStatuses,
                                   String encounterName, String reason) {
        List<PatientStatus> patientStatusList = patientStatusRepository.findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(
                memberId, encounterTypes, patientStatuses);
        if (Objects.nonNull(reason)) {
            patientStatusList = filterPatientStatusByReason(patientStatusList, reason);
        }
        if (Objects.nonNull(encounterName)) {
            patientStatusList = patientStatusList.stream().filter(patientStatus -> encounterName.equals(patientStatus.getEncounterName())).toList();
        }
        patientStatusList.forEach(patientStatus -> {
            if (Objects.isNull(reason) || patientStatus.getReferredReasons().isEmpty()) {
                patientStatus.setPatientStatus(Constants.RECOVERED);
                patientStatus.setReferredReasons(new ArrayList<>());
            }
            if (Objects.nonNull(userId)) {
                patientStatus.setUpdatedBy(userId);
            }
            patientStatusRepository.save(patientStatus);
        });
    }

    private List<PatientStatus> filterPatientStatusByReason(List<PatientStatus> patientStatusList, String reason) {
        List<String> reasons = Arrays.stream(reason.split(Constants.COMMA))
                .map(String::trim).sorted().toList();
        return patientStatusList.stream()
                .filter(patientStatus -> !patientStatus.getReferredReasons().isEmpty())
                .filter(patientStatus -> {
                    List<String> matchedReasons = new ArrayList<>();
                    List<String> unmatchedReasons = new ArrayList<>();

                    for (String patientStatusReason : patientStatus.getReferredReasons()) {
                        List<String> splitReason = Arrays.stream(patientStatusReason.split(Constants.COMMA))
                                .map(String::trim)
                                .sorted()
                                .toList();

                        if (splitReason.equals(reasons)) {
                            matchedReasons.add(patientStatusReason);
                        } else {
                            unmatchedReasons.add(patientStatusReason);
                        }
                    }

                    if (!matchedReasons.isEmpty()) {
                        patientStatus.setReferredReasons(unmatchedReasons);
                        return true;
                    }

                    return false;
                })
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void savePatientStatus(AssessmentDTO assessmentDTO) {
        PatientStatusRequestDTO patientStatusRequestDTO = new PatientStatusRequestDTO();
        patientStatusRequestDTO.setEncounterType(assessmentDTO.getReferralTicketType());
        patientStatusRequestDTO.setEncounterName(assessmentDTO.getAssessmentType());
        patientStatusRequestDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        patientStatusRequestDTO.setPatientId(assessmentDTO.getEncounter().getPatientId());
        patientStatusRequestDTO.setPatientStatus(Constants.REFERRED);
        patientStatusRequestDTO.setReferredReason(assessmentDTO.getReferredReasons());
        patientStatusRequestDTO.setType(Constants.MEDICAL_REVIEW);
        patientStatusRequestDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        savePatientStatus(patientStatusRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveFamilyPlanningStatus(AssessmentDTO assessmentDTO) {
        PatientStatusRequestDTO patientStatusRequestDTO = new PatientStatusRequestDTO();
        patientStatusRequestDTO.setEncounterType(Constants.FAMILY_PLANNING);
        patientStatusRequestDTO.setEncounterName(Constants.FAMILY_PLANNING);
        patientStatusRequestDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        patientStatusRequestDTO.setPatientId(assessmentDTO.getEncounter().getPatientId());
        patientStatusRequestDTO.setPatientStatus(Constants.REFERRED);
        patientStatusRequestDTO.setReferredReason(Constants.FAMILY_PLANNING_CONSULT);
        patientStatusRequestDTO.setType(Constants.MEDICAL_REVIEW);
        patientStatusRequestDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        savePatientStatus(patientStatusRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void savePatientStatus(FollowUpDTO followUp, CallRegister callRegister) {
        PatientStatusRequestDTO patientStatusRequestDTO = new PatientStatusRequestDTO();
        patientStatusRequestDTO.setEncounterType(callRegister.getEncounterType());
        patientStatusRequestDTO.setEncounterName(callRegister.getEncounterName());
        patientStatusRequestDTO.setMemberId(callRegister.getMemberId());
        patientStatusRequestDTO.setPatientId(callRegister.getPatientId());
        patientStatusRequestDTO.setPatientStatus(Constants.REFERRED);
        patientStatusRequestDTO.setReferredReason(callRegister.getReason());
        patientStatusRequestDTO.setType(Constants.MEDICAL_REVIEW);
        patientStatusRequestDTO.setProvenance(followUp.getProvenance());
        savePatientStatus(patientStatusRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void savePatientStatus(GeneralMedicalReviewSummaryDTO summaryDTO) {
        PatientStatusRequestDTO patientStatusRequestDTO = new PatientStatusRequestDTO();
        patientStatusRequestDTO.setEncounterType(summaryDTO.getCategory());
        patientStatusRequestDTO.setEncounterName(summaryDTO.getEncounterType());
        patientStatusRequestDTO.setMemberId(summaryDTO.getMemberId());
        patientStatusRequestDTO.setPatientId(summaryDTO.getPatientId());
        patientStatusRequestDTO.setPatientStatus(Constants.ON_TREATMENT);
        patientStatusRequestDTO.setReferredReason(summaryDTO.getReason());
        patientStatusRequestDTO.setType(Constants.MEDICAL_REVIEW);
        patientStatusRequestDTO.setProvenance(summaryDTO.getProvenance());
        savePatientStatus(patientStatusRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveFamilyPlanningStatus(EncounterDetailsDTO encounterDetailsDTO) {
        PatientStatusRequestDTO patientStatusRequestDTO = new PatientStatusRequestDTO();
        patientStatusRequestDTO.setEncounterType(Constants.FAMILY_PLANNING);
        patientStatusRequestDTO.setEncounterName(Constants.FAMILY_PLANNING);
        patientStatusRequestDTO.setMemberId(encounterDetailsDTO.getMemberId());
        patientStatusRequestDTO.setPatientId(encounterDetailsDTO.getPatientId());
        patientStatusRequestDTO.setPatientStatus(Constants.REFERRED);
        patientStatusRequestDTO.setReferredReason(Constants.FAMILY_PLANNING_CONSULT);
        patientStatusRequestDTO.setType(Constants.MEDICAL_REVIEW);
        patientStatusRequestDTO.setProvenance(encounterDetailsDTO.getProvenance());
        savePatientStatus(patientStatusRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void savePatientStatus(ReferralDetailsDTO referralDetailsDTO) {
        PatientStatusRequestDTO patientStatusRequestDTO = new PatientStatusRequestDTO();
        patientStatusRequestDTO.setEncounterType(referralDetailsDTO.getCategory());
        patientStatusRequestDTO.setEncounterName(referralDetailsDTO.getAssessmentName());
        patientStatusRequestDTO.setMemberId(referralDetailsDTO.getMemberId());
        patientStatusRequestDTO.setPatientId(referralDetailsDTO.getPatientId());
        patientStatusRequestDTO.setPatientStatus(Constants.REFERRED);
        patientStatusRequestDTO.setReferredReason(referralDetailsDTO.getReferredReason());
        patientStatusRequestDTO.setType(Constants.MEDICAL_REVIEW);
        patientStatusRequestDTO.setProvenance(referralDetailsDTO.getProvenance());
        savePatientStatus(patientStatusRequestDTO);
    }

}
