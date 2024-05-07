package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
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
        createAssessmentFollowUp(assessmentDTO);
        return assessmentDTO;
    }

    /**
     * Create Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void createAssessmentFollowUp(AssessmentDTO assessmentDTO) {
        boolean isFollowUpCreate = Boolean.TRUE;
        if (assessmentDTO.getAssessmentType().equals(Constants.ANC) || assessmentDTO.getAssessmentType().equals(Constants.PNC)
                || assessmentDTO.getAssessmentType().equals(Constants.CHILDHOOD_VISIT)) {
            isFollowUpCreate = closePreviousFollowUpsAndCheckIfLatest(assessmentDTO);
        }
        if (isFollowUpCreate && (assessmentDTO.getEncounter().isReferred()
                || Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate()))) {
            FollowUpDTO followUpDTO = constructAssessmentFollowUpDetails(assessmentDTO,
                    assessmentDTO.getEncounter().isReferred() ? AppointmentType.REFERRED : AppointmentType.HH_VISIT);
            followUpService.createFollowUp(followUpDTO);
        }
    }


    /**
     * Close previous followup that happened before provided assessment date
     *
     * @param assessmentDTO - assessment object
     * @return is latest
     */
    private boolean closePreviousFollowUpsAndCheckIfLatest(AssessmentDTO assessmentDTO) {
        Date assessmentDate = assessmentDTO.getEncounter().getProvenance().getCreatedAt();
        List<CallRegister> callRegisters = callRegisterRepository.findByEncounterTypeAndTypeAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getAssessmentType(), AppointmentType.HH_VISIT, Boolean.FALSE);
        callRegisters.stream()
                .filter(callRegister -> assessmentDate.after(callRegister.getEncounterDate()))
                .forEach(callRegister -> {
                    callRegister.setIsCompleted(Boolean.TRUE);
                    callRegisterRepository.save(callRegister);
                    if (Constants.RECOVERED.equals(assessmentDTO.getPatientStatus())) {
                        RequestDTO requestDTO = new RequestDTO();
                        requestDTO.setPatientStatus(Constants.RECOVERED);
                        requestDTO.setAssessmentId(callRegister.getEncounterId());
                        requestDTO.setCloseReferralTicket(Boolean.TRUE);
                        requestDTO.setProvenance(assessmentDTO.getEncounter().getProvenance());
                        fhirServiceApiInterface.updateReferralTicketByAssessmentId(CommonUtil.getAuthToken(),
                                CommonUtil.getClient(), requestDTO);
                    }
                });
        boolean isAnyEncounterAfterAssessmentDate = callRegisters.stream()
                .anyMatch(callRegister -> !assessmentDate.after(callRegister.getEncounterDate()));
        return !isAnyEncounterAfterAssessmentDate;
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
        followUpDTO.setEncounterType(assessmentDTO.getAssessmentType());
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
