package com.mdtlabs.coreplatform.spiceservice.assessment.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.spiceservice.callregister.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;

@Service
public class AssessmentServiceImpl implements AssessmentService {

	@Autowired
	private FhirServiceApiInterface fhirServiceApiInterface;

	@Autowired
	private CallRegisterRepository callRegisterRepository;

	/**
	 * {@inheritDoc}
	 */
	@Override
	public AssessmentDTO createAssessment(AssessmentDTO assessmentDTO) {
		return fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(), assessmentDTO);
	}

	/**
	 * saving Followup
	 *
	 * @param assessmentDTO        - assessment DTO
	 * @param type                 - type of followup
	 * @param patientAssessmentDTO - Assessment DTO
	 */
	@Override
	public void createFollowUpDetails(AssessmentDTO assessmentDTO, AppointmentType type, AssessmentDTO patientAssessmentDTO) {
		CallRegister callRegister = setCallRegisterDetails(assessmentDTO, type,patientAssessmentDTO);
		callRegisterRepository.save(callRegister);
	}

	/**
	 * set Followup of Assessment
	 *
	 * @param assessmentDTO        - assessment object
	 * @param appointmentType      - Enum appointment type
	 * @param patientAssessmentDTO - AssessmentDTO
	 * @return Followup object
	 */
	private static CallRegister setCallRegisterDetails(AssessmentDTO assessmentDTO, AppointmentType appointmentType, AssessmentDTO patientAssessmentDTO) {
		CallRegister callRegister = new CallRegister();
		callRegister.setPatientId(assessmentDTO.getPatientId());
		callRegister.setReason(assessmentDTO.getReferredReasons());
		callRegister.setPatientStatus(assessmentDTO.getPatientStatus());
		callRegister.setHouseholdId(assessmentDTO.getHouseholdId());
		callRegister.setNextVisitDate(assessmentDTO.getSummary().getNextVisitDate());
		callRegister.setReferredSiteId(assessmentDTO.getSummary().getReferredSiteId());
		callRegister.setMemberId(assessmentDTO.getMemberId());
		callRegister.setType(appointmentType);
		callRegister.setAssessmentId(patientAssessmentDTO.getId());
		callRegister.setVillageId(patientAssessmentDTO.getVillageId());
		return callRegister;
	}


}
