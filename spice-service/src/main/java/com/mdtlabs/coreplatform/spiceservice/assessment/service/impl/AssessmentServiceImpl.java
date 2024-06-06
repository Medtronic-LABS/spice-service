package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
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

import java.util.Arrays;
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
        boolean hasNextVisitDate =
                !Objects.isNull(assessmentDTO.getSummary()) &&  Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        String assessmentType = assessmentDTO.getAssessmentType();
        if (assessmentType.equals(Constants.ANC) || assessmentType.equals(Constants.PNC)
                || assessmentType.equals(Constants.CHILDHOOD_VISIT)) {
            createRMNCHFollowUp(assessmentDTO);
        } else {
            if (assessmentType.equals(Constants.ICCM)) {
                createMUACFollowUp(assessmentDTO);
            }
            if (isReferred || hasNextVisitDate) {
                createFollowUp(assessmentDTO,
                        assessmentDTO.getEncounter().isReferred() ? AppointmentType.REFERRED : AppointmentType.HH_VISIT, null);
            } else {
                closePreviousFollowUps(assessmentDTO, assessmentDTO.getReferredReasons());
            }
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
        boolean hasNextVisitDate =
                !Objects.isNull(assessmentDTO.getSummary()) && Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate());
        closePreviousFollowUps(assessmentDTO, null);
        if (isReferred) {
            createFollowUp(assessmentDTO, AppointmentType.REFERRED, null);
        }
        if (hasNextVisitDate) {
            createFollowUp(assessmentDTO, AppointmentType.HH_VISIT,
                    StringUtil.concatString(assessmentType, Constants.HYPHEN,
                            String.valueOf(assessmentDTO.getEncounter().getVisitNumber())));
        }
    }

    /**
     * Create MUAC Assessment followup
     *
     * @param assessmentDTO - assessment object
     */
    private void createMUACFollowUp(AssessmentDTO assessmentDTO) {
        String muacCode = assessmentDTO.getAssessmentDetails().getIccm().getNutritionalStatusDetails().getMuacCode();
        if (Constants.MUAC_RED.equals(muacCode) || Constants.MUAC_YELLOW.equals(muacCode)) {
            createFollowUp(assessmentDTO, AppointmentType.HH_VISIT, Constants.MUAC);
        } else if (Constants.MUAC_GREEN.equals(muacCode)) {
            closePreviousFollowUps(assessmentDTO, Constants.MUAC);
        }
    }

    /**
     * Close previous followup that happened before provided assessment date
     *
     * @param assessmentDTO - assessment object
     * @param reason        - reason
     */
    private void closePreviousFollowUps(AssessmentDTO assessmentDTO, String reason) {
        Date assessmentDate = assessmentDTO.getEncounter().getProvenance().getCreatedAt();
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeAndTypeInAndIsCompletedAndIsDeletedFalse(
                assessmentDTO.getEncounter().getMemberId(), assessmentDTO.getReferralTicketType(), List.of(AppointmentType.HH_VISIT), Boolean.FALSE);
        if (Objects.nonNull(reason)) {
            List<String> reasons = Arrays.stream(reason.split(Constants.COMMA))
                    .map(referredReason -> referredReason.trim()).sorted().toList();
            callRegisters = callRegisters.stream().filter(callRegister -> Objects.nonNull(callRegister.getReason()))
                    .filter(callRegister -> reasons.equals(Arrays.stream(callRegister.getReason().split(Constants.COMMA))
                            .map(callRegisterReason -> callRegisterReason.trim()).sorted().toList())).toList();
        }
        callRegisters.stream()
                .filter(callRegister -> assessmentDate.after(callRegister.getEncounterDate()))
                .forEach(callRegister -> {
                    closeReferralTicket(callRegister.getMemberId(), callRegister.getEncounterType(), reason, assessmentDTO.getEncounter().getProvenance());
                    callRegister.setIsCompleted(Boolean.TRUE);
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
        followUpDTO.setReason(Objects.nonNull(reason) ? reason : assessmentDTO.getReferredReasons());
        followUpDTO.setPatientStatus(AppointmentType.REFERRED.equals(appointmentType) ? Constants.REFERRED :
                Constants.ON_TREATMENT);
        followUpDTO.setHouseholdId(assessmentDTO.getEncounter().getHouseholdId());
        if (!Objects.isNull(assessmentDTO.getSummary())) {
            followUpDTO.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
            followUpDTO.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
        }
        followUpDTO.setEncounterDate(assessmentDTO.getEncounter().getProvenance().getCreatedAt());
        followUpDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        followUpDTO.setType(appointmentType);
        followUpDTO.setEncounterId(assessmentDTO.getId());
        followUpDTO.setVillageId(assessmentDTO.getVillageId());
        return followUpDTO;
    }

    /**
     * This method is used to close referral ticket
     *
     * @param memberId      - member id
     * @param category      - category
     * @param reason        - reason
     * @param provenanceDTO - ProvenanceDTO
     */
    private void closeReferralTicket(String memberId, String category, String reason, ProvenanceDTO provenanceDTO) {
        RequestDTO requestDTO = getReferralRequestDTO(memberId, category, reason, provenanceDTO);
        fhirServiceApiInterface.updateReferralTicketByMemberId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), requestDTO);
    }

    /**
     * This method is used to populate referral request details
     *
     * @param memberId      - member id
     * @param category      - category
     * @param reason        - reason
     * @param provenanceDTO - ProvenanceDTO
     * @return RequestDTO
     */
    private RequestDTO getReferralRequestDTO(String memberId, String category, String reason, ProvenanceDTO provenanceDTO) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientStatus(Constants.RECOVERED);
        requestDTO.setTicketType(Constants.ASSESSMENT);
        requestDTO.setCategory(category);
        requestDTO.setMemberId(memberId);
        requestDTO.setCloseReferralTicket(Boolean.TRUE);
        requestDTO.setProvenance(provenanceDTO);
        requestDTO.setReason(reason);
        return requestDTO;
    }

}
