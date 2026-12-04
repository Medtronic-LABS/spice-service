package com.mdtlabs.coreplatform.spiceservice.bplog.service.impl;

import java.util.Objects;

import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.bplog.service.BpLogService;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientBpLogsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * <p>
 * This class implements the BpLogService interface and contains actual business
 * logic to perform operations on BpLog entity.
 * </p>
 *
 */
@Service
public class BpLogServiceImpl implements BpLogService {

	private final FhirServiceApiInterface fhirServiceApiInterface;

	private final FollowUpService followUpService;


	@Autowired
	public BpLogServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, FollowUpService followUpService) {
		this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.followUpService = followUpService;
	}

	/**
	 * {@inheritDoc}
	 */
	@Transactional
	public BpLogDTO addBpLog(BpLogDTO bpLogDTO) {
		Logger.logDebug("In BpLogServiceImpl, create new bp log information");
		validateBpLogDTO(bpLogDTO);
		bpLogDTO.setType(Constants.MEDICAL_REVIEW);
		AssessmentDTO patientAssessmentDTO = fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(),
				constructAssessmentDTO(bpLogDTO));
		if (Objects.nonNull(patientAssessmentDTO.getNextBpAssessmentDate())) {
			createCallRegister(patientAssessmentDTO);
		}
		// TODO nextBpAssessmentDate calculation based on the patient treatment plan
		return bpLogDTO;
	}

	/**
	 * Validate the bp log details
	 *
	 * @param bpLogDTO bpLogDTO to validate the details
	 */
	private void validateBpLogDTO(BpLogDTO bpLogDTO) {
		if (Objects.isNull(bpLogDTO.getRelatedPersonFhirId())) {
			throw new DataNotFoundException(3000);
		}
		if (Objects.isNull(bpLogDTO.getAssessmentOrganizationId())) {
			throw new DataNotFoundException(3002);
		}
	}

	/**
	 * Construct the assessment details using bp log details
	 *
	 * @param bpLogDTO bp log details
	 * @return AssessmentDTO
	 */
	private AssessmentDTO constructAssessmentDTO(BpLogDTO bpLogDTO) {
		AssessmentDTO assessmentDTO = new AssessmentDTO();
		assessmentDTO.setMemberReference(bpLogDTO.getRelatedPersonFhirId());
		assessmentDTO.setPatientReference(bpLogDTO.getPatientId());
		assessmentDTO.setAssessmentType(Constants.NON_COMMUNITY);
		assessmentDTO.setType(bpLogDTO.getType());
		assessmentDTO.setAssessmentTakenOn(bpLogDTO.getBpTakenOn());
		assessmentDTO.setAssessmentOrganizationId(bpLogDTO.getAssessmentOrganizationId());
		assessmentDTO.setCvdRiskLevel(bpLogDTO.getCvdRiskLevel());
		assessmentDTO.setCvdRiskScore(bpLogDTO.getCvdRiskScore());
		assessmentDTO.setCvdRiskScoreDisplay(bpLogDTO.getCvdRiskScoreDisplay());
		assessmentDTO.setBpLog(bpLogDTO);
		assessmentDTO.setBioMetrics(bpLogDTO.getBioMetrics());
		assessmentDTO.setEncounter(constructEncounterDetailDTO(bpLogDTO));
		assessmentDTO.setAssessmentType(Constants.NON_COMMUNITY);
		assessmentDTO.setTemperature(bpLogDTO.getTemperature());
		assessmentDTO.setBioData(bpLogDTO.getBioData());
		assessmentDTO.setNcdSymptoms(bpLogDTO.getNcdSymptoms());
		return assessmentDTO;
	}

	/**
	 * Construct the encounter details using bp log details
	 *
	 * @param bpLogDTO bp log details
	 * @return EncounterDetailsDTO
	 */
	private EncounterDetailsDTO constructEncounterDetailDTO(BpLogDTO bpLogDTO) {
		EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
		encounterDetailsDTO.setProvenance(bpLogDTO.getProvenance());
		encounterDetailsDTO.setVisitId(bpLogDTO.getEncounterId());
		encounterDetailsDTO.setPatientVisitId(bpLogDTO.getEncounterId());
		return encounterDetailsDTO;
	}

	/**
	 * {@inheritDoc}
	 */
	public PatientBpLogsDTO getPatientBpLogsWithSymptoms(RequestDTO requestData) {
		Logger.logDebug("In BpLogServiceImpl, get patient bp log value with symptoms");
		if (Objects.isNull(requestData.getMemberId())) {
			throw new DataNotFoundException(3000);
		}
        return fhirServiceApiInterface.getBpLogList(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestData);
	}


	/**
	 * <p>
	 * This function Creates and updates patients registers for the patient
	 * </p>
	 *
	 * @param assessmentDTO {@link AssessmentDTO} request that contains the patient related details
	 */
	private void createCallRegister(AssessmentDTO assessmentDTO) {
		CallRegister callRegister = new CallRegister();
		callRegister.setMemberId(assessmentDTO.getMemberReference());
		callRegister.setPatientId(Objects.nonNull(assessmentDTO.getPatientId())
				? assessmentDTO.getPatientId() : assessmentDTO.getPatientReference());
		callRegister.setIsInitiated(Boolean.FALSE);
		callRegister.setType(AppointmentType.ASSESSMENT);
		callRegister.setIsWrongNumber(Boolean.FALSE);
		callRegister.setVillageId(assessmentDTO.getVillageId());
		callRegister.setNextBPAssessmentDate(assessmentDTO.getNextBpAssessmentDate());
		callRegister.setReferredSiteId(assessmentDTO.getAssessmentOrganizationId());
		followUpService.addCallRegister(callRegister, Boolean.TRUE);
	}
}
