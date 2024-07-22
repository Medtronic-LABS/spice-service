package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Service
public class AssessmentServiceImpl implements AssessmentService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Autowired
    private FollowUpService followUpService;

    @Autowired
    private CallRegisterRepository callRegisterRepository;

    @Value("${app.successful-call-attempts}")
    private int successfulCallAttempts;

    /**
     * {@inheritDoc}
     */
    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        setReferralTicketType(assessmentDTO);
        preAssessmentFollowUp(assessmentDTO);
        AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
        assessmentDTO.setId(patientAssessmentDTO.getId());
        assessmentDTO.setReferralTicketType(patientAssessmentDTO.getReferralTicketType());
        postAssessmentFollowUp(assessmentDTO);
        return assessmentDTO;
    }

    /**
     * This method is used to set referral ticket type
     *
     * @param assessmentDTO - assessment object
     */
    private void setReferralTicketType(AssessmentDTO assessmentDTO) {
        String assessmentType = assessmentDTO.getAssessmentType();
        if (Constants.ICCM.equals(assessmentType) || Constants.OTHER_SYMPTOMS.equals(assessmentType)) {
            assessmentDTO.setReferralTicketType(Constants.ICCM);
        } else if (Constants.ANC.equals(assessmentType) || Constants.PNC_MOTHER.equals(assessmentType) ||
                Constants.PNC_NEONATE.equals(assessmentType) || Constants.CHILDHOOD_VISIT.equals(assessmentType)) {
            assessmentDTO.setReferralTicketType(Constants.RMNCH);
        }
    }

    /**
     * Pre Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void preAssessmentFollowUp(AssessmentDTO assessmentDTO) {
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary()) && Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        if (hasNextVisitDate) {
            List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeAndTypeInAndIsCompletedAndIsDeletedFalse(
                    assessmentDTO.getEncounter().getMemberId(), assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), Boolean.FALSE);
            if (callRegisters.size() >= successfulCallAttempts) {
                closeFollowUps(assessmentDTO, assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), assessmentDTO.getReferredReasons());
                assessmentDTO.setPatientStatus(Constants.REFERRED);
                assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
                assessmentDTO.getSummary().setReferredSiteId(assessmentDTO.getEncounter().getProvenance().getOrganizationId());
                assessmentDTO.getSummary().setNextVisitDate(null);
            }
        }
        if (Objects.nonNull(assessmentDTO.getFollowUpId())) {
            ModelMapper mapper = new ModelMapper();
            CallRegister callRegister = callRegisterRepository.findByIdAndIsDeletedFalse(assessmentDTO.getFollowUpId());
            assessmentDTO.setFollowUp(mapper.map(callRegister, FollowUpDTO.class));
        }
    }


    /**
     * Post Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void postAssessmentFollowUp(AssessmentDTO assessmentDTO) {
        String referralTicketType = assessmentDTO.getReferralTicketType();
        if (Constants.ICCM.equals(referralTicketType)) {
            createICCMFollowUp(assessmentDTO);
        } else if (Constants.RMNCH.equals(referralTicketType)) {
            createRMNCHFollowUp(assessmentDTO);
        }
    }

    /**
     * Create ICCM Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void createICCMFollowUp(AssessmentDTO assessmentDTO) {
        boolean isReferred = assessmentDTO.getEncounter().isReferred();
        String referralTicketType = assessmentDTO.getReferralTicketType();
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary()) && Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        if (isReferred) {
            closeFollowUps(assessmentDTO, assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), assessmentDTO.getReferredReasons());
            createFollowUp(assessmentDTO,
                    AppointmentType.REFERRED, assessmentDTO.getReferredReasons());
        } else if (hasNextVisitDate) {
            createFollowUp(assessmentDTO,
                    AppointmentType.HH_VISIT, assessmentDTO.getReferredReasons());
        } else if (Objects.nonNull(assessmentDTO.getFollowUp()) && assessmentDTO.getFollowUp().getEncounterType().equals(referralTicketType)) {
            closeFollowUps(assessmentDTO, assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), assessmentDTO.getFollowUp().getReason());
        }
    }

    /**
     * Create RMNCH Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void createRMNCHFollowUp(AssessmentDTO assessmentDTO) {
        String assessmentType = assessmentDTO.getAssessmentType();
        boolean isReferred = assessmentDTO.getEncounter().isReferred();
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary()) && Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        boolean isMiscarriage = Constants.ANC.equals(assessmentType) && Objects.nonNull(assessmentDTO.getAssessmentDetails().getAnc())
                && Boolean.TRUE.equals(assessmentDTO.getAssessmentDetails().getAnc().getMiscarriage());
        boolean isPncAncFirstVisit = assessmentDTO.getEncounter().getVisitNumber() == Constants.ONE &&
                (Constants.ANC.equals(assessmentType) || Constants.PNC_MOTHER.equals(assessmentType));
        if (isMiscarriage || isPncAncFirstVisit) {
            closeFollowUps(assessmentDTO, assessmentDTO.getReferralTicketType(),
                    List.of(AppointmentType.HH_VISIT, AppointmentType.REFERRED, AppointmentType.MEDICAL_REVIEW), null);
        } else {
            closeFollowUps(assessmentDTO, assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), null);
        }
        if (isReferred) {
            createFollowUp(assessmentDTO, AppointmentType.REFERRED, assessmentDTO.getReferredReasons());
        }
        if (hasNextVisitDate) {
            createFollowUp(assessmentDTO, AppointmentType.HH_VISIT,
                    String.format(Constants.RMNCH_VISIT_REASON, Constants.RMNCH_VISIT_MAPPING.get(assessmentType),
                            assessmentDTO.getEncounter().getVisitNumber()));
        }
    }

    /**
     * Close followups
     *
     * @param assessmentDTO      - assessment object
     * @param referralTicketType - referral ticket type
     * @param appointmentTypes   - appointment types
     * @param reason             - reason
     */
    private void closeFollowUps(AssessmentDTO assessmentDTO, String referralTicketType, List<AppointmentType> appointmentTypes, String reason) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getEncounter().getMemberId(), referralTicketType, appointmentTypes, Boolean.FALSE);
        if (Objects.nonNull(reason)) {
            List<String> reasons = Arrays.stream(reason.split(Constants.COMMA))
                    .map(String::trim).sorted().toList();
            callRegisters = callRegisters.stream().filter(callRegister -> Objects.nonNull(callRegister.getReason()))
                    .filter(callRegister -> reasons.equals(Arrays.stream(callRegister.getReason().split(Constants.COMMA))
                            .map(String::trim).sorted().toList())).toList();
        }
        callRegisters.forEach(callRegister -> {
                    callRegister.setIsCompleted(Boolean.TRUE);
                    callRegister.setLastInteractionMode(InteractionMode.ASSESSMENT);
                    callRegister.setUpdatedBy(assessmentDTO.getEncounter().getProvenance().getSpiceUserId());
                    callRegisterRepository.save(callRegister);
                });
    }

    /**
     * Create followup
     *
     * @param assessmentDTO   - assessment object
     * @param appointmentType - Enum appointment type
     */
    private void createFollowUp(AssessmentDTO assessmentDTO,
                                AppointmentType appointmentType, String reason) {
        FollowUpDTO followUpDTO = constructAssessmentFollowUpDetails(assessmentDTO, appointmentType, reason);
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Construct Assessment followup details
     *
     * @param assessmentDTO   - assessment object
     * @param appointmentType - Enum appointment type
     * @return FollowUpDTO
     */
    private FollowUpDTO constructAssessmentFollowUpDetails(AssessmentDTO assessmentDTO,
                                                           AppointmentType appointmentType, String reason) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(assessmentDTO.getEncounter().getPatientId());
        followUpDTO.setEncounterType(assessmentDTO.getReferralTicketType());
        followUpDTO.setReason(reason);
        followUpDTO.setPatientStatus(AppointmentType.REFERRED.equals(appointmentType) ? Constants.REFERRED :
                Constants.ON_TREATMENT);
        followUpDTO.setHouseholdId(assessmentDTO.getEncounter().getHouseholdId());
        if (Objects.nonNull(assessmentDTO.getSummary())) {
            followUpDTO.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
            followUpDTO.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
        }
        followUpDTO.setEncounterName(assessmentDTO.getAssessmentType());
        followUpDTO.setEncounterDate(assessmentDTO.getEncounter().getProvenance().getModifiedDate());
        followUpDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        followUpDTO.setType(appointmentType);
        followUpDTO.setEncounterId(assessmentDTO.getId());
        followUpDTO.setVillageId(assessmentDTO.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.ASSESSMENT);
        followUpDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
        return followUpDTO;
    }
}
