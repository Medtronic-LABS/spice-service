package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;

import java.util.Objects;

@Service
public class AssessmentServiceImpl implements AssessmentService {

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    @Autowired
    private FollowUpService followUpService;

    /**
     * {@inheritDoc}
     */
    @Override
    public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
        AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
        if (assessmentDTO.getEncounter().isReferred() || Objects.nonNull(assessmentDTO.getSummary().getNextVisitDate())) {
            FollowUpDTO followUpDTO = constructFollowUpDetails(patientAssessmentDTO.getId(), assessmentDTO,
                    assessmentDTO.getEncounter().isReferred() ? AppointmentType.REFERRED : AppointmentType.HH_VISIT);
            followUpService.createFollowUp(followUpDTO);
        }
        return patientAssessmentDTO;
    }

    /**
     * Set Assessment followup details
     *
     * @param assessmentId    - assessment id
     * @param assessmentDTO   - assessment object
     * @param appointmentType - Enum appointment type
     * @return FollowUpDTO
     */
    private FollowUpDTO constructFollowUpDetails(String assessmentId, AssessmentDTO assessmentDTO,
                                                 AppointmentType appointmentType) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(assessmentDTO.getPatientId());
        followUpDTO.setEncounterType(assessmentDTO.getAssessmentType());
        followUpDTO.setReason(assessmentDTO.getReferredReasons());
        followUpDTO.setPatientStatus(assessmentDTO.getPatientStatus());
        followUpDTO.setHouseholdId(assessmentDTO.getEncounter().getHouseholdId());
        followUpDTO.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
        followUpDTO.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
        followUpDTO.setEncounterDate(assessmentDTO.getEncounter().getProvenance().getCreatedAt());
        followUpDTO.setMemberId(assessmentDTO.getEncounter().getMemberId());
        followUpDTO.setType(appointmentType);
        followUpDTO.setAssessmentId(assessmentId);
        followUpDTO.setVillageId(assessmentDTO.getVillageId());
        return followUpDTO;
    }

}
