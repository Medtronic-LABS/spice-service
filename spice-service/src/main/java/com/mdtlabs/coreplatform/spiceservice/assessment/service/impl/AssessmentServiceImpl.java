package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;

import java.util.Date;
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

    /**
     * {@inheritDoc}
     */
    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
        assessmentDTO.setId(patientAssessmentDTO.getId());
        assessmentDTO.setReferralTicketType(patientAssessmentDTO.getReferralTicketType());
        createAssessmentFollowUp(assessmentDTO);
        return assessmentDTO;
    }

    /**
     * Create Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void createAssessmentFollowUp(AssessmentDTO assessmentDTO) {
        boolean isReferred = assessmentDTO.getEncounter().isReferred();
        boolean hasNextVisitDate = Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        String assessmentType = assessmentDTO.getReferralTicketType();
        if (assessmentType.equals(Constants.ANC) || assessmentType.equals(Constants.PNC)
                || assessmentType.equals(Constants.CHILDHOOD_VISIT)) {
            boolean isFollowUpCreate = closePreviousFollowUpsAndCheckIfLatest(assessmentDTO, null);
            if (isReferred) {
                createFollowUp(assessmentDTO, AppointmentType.REFERRED);
            }
            if (isFollowUpCreate && hasNextVisitDate) {
                createFollowUp(assessmentDTO, AppointmentType.HH_VISIT);
            }
        } else {
            if (isReferred || hasNextVisitDate) {
                createFollowUp(assessmentDTO,
                        assessmentDTO.getEncounter().isReferred() ? AppointmentType.REFERRED : AppointmentType.HH_VISIT);
            } else {
                closePreviousFollowUpsAndCheckIfLatest(assessmentDTO, assessmentDTO.getReferredReasons());
            }
        }
    }


    /**
     * Close previous followup that happened before provided assessment date
     *
     * @param assessmentDTO - assessment object
     * @param reason        - reason
     * @return is latest
     */
    private boolean closePreviousFollowUpsAndCheckIfLatest(AssessmentDTO assessmentDTO, String reason) {
        Date assessmentDate = assessmentDTO.getEncounter().getProvenance().getCreatedAt();
        List<CallRegister> callRegisters = callRegisterRepository.findByEncounterTypeAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), Boolean.FALSE);
        if (Objects.nonNull(reason)) {
            callRegisters = callRegisters.stream().filter(callRegister -> callRegister.getReason().equals(reason)).toList();
        }
        callRegisters.stream()
                .filter(callRegister -> assessmentDate.after(callRegister.getEncounterDate()))
                .forEach(callRegister -> {
                    callRegister.setIsCompleted(Boolean.TRUE);
                    callRegisterRepository.save(callRegister);
                });
        boolean isAnyEncounterAfterAssessmentDate = callRegisters.stream()
                .anyMatch(callRegister -> !assessmentDate.after(callRegister.getEncounterDate()));
        return !isAnyEncounterAfterAssessmentDate;
    }

    /**
     * Create followup
     *
     * @param assessmentDTO   - assessment object
     * @param appointmentType - Enum appointment type
     */
    private void createFollowUp(AssessmentDTO assessmentDTO,
                                AppointmentType appointmentType) {
        FollowUpDTO followUpDTO = constructAssessmentFollowUpDetails(assessmentDTO, appointmentType);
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
                                                           AppointmentType appointmentType) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(assessmentDTO.getEncounter().getPatientId());
        followUpDTO.setEncounterType(assessmentDTO.getReferralTicketType());
        followUpDTO.setReason(assessmentDTO.getReferredReasons());
        followUpDTO.setPatientStatus(assessmentDTO.getPatientStatus());
        followUpDTO.setHouseholdId(assessmentDTO.getEncounter().getHouseholdId());
        followUpDTO.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
        followUpDTO.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
        followUpDTO.setEncounterDate(assessmentDTO.getEncounter().getProvenance().getCreatedAt());
        followUpDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        followUpDTO.setType(appointmentType);
        followUpDTO.setEncounterId(assessmentDTO.getId());
        followUpDTO.setVillageId(assessmentDTO.getVillageId());
        return followUpDTO;
    }

}
