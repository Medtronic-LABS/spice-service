package com.mdtlabs.coreplatform.spiceservice.bplog.service.impl;


import java.util.Objects;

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
import com.mdtlabs.coreplatform.spiceservice.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PatientBpLogsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;

/**
 * <p>
 * This class implements the BpLogService interface and contains actual business
 * logic to perform operations on BpLog entity.
 * </p>
 *
 */
@Service
public class BpLogServiceImpl implements BpLogService {

	private final PatientTreatmentPlanService patientTreatmentPlanService;

	private final FhirServiceApiInterface fhirServiceApiInterface;

	@Autowired
	public BpLogServiceImpl(PatientTreatmentPlanService patientTreatmentPlanService,
							FhirServiceApiInterface fhirServiceApiInterface) {
		this.patientTreatmentPlanService = patientTreatmentPlanService;
		this.fhirServiceApiInterface = fhirServiceApiInterface;
	}

	/**
	 * {@inheritDoc}
	 */
	@Transactional
	public BpLogDTO addBpLog(BpLogDTO bpLogDTO) {
		Logger.logInfo("In BpLogServiceImpl, create new bp log information");
		validateBpLogDTO(bpLogDTO);
		bpLogDTO.setType(Constants.ASSESSMENT_TYPE_MEDICAL_REVIEW);
		fhirServiceApiInterface.assessmentCreate(CommonUtil.getAuthToken(), CommonUtil.getClient(),
				constructAssessmentDTO(bpLogDTO));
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
		if (Objects.isNull(bpLogDTO.getPatientId())) {
			throw new DataNotFoundException(3001);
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
		assessmentDTO.setRelatedPersonFhirId(bpLogDTO.getRelatedPersonFhirId());
		assessmentDTO.setPatientId(bpLogDTO.getPatientId());
		assessmentDTO.setAssessmentType(bpLogDTO.getType());
		assessmentDTO.setAssessmentTakenOn(bpLogDTO.getBpTakenOn());
		assessmentDTO.setAssessmentOrganizationId(bpLogDTO.getAssessmentOrganizationId());
		assessmentDTO.setBpLog(bpLogDTO);
		assessmentDTO.setBioMetrics(constructBioMetricsDTO(bpLogDTO));
		assessmentDTO.setEncounter(constructEncounterDetailDTO(bpLogDTO));
		assessmentDTO.setAssessmentProcessType(Constants.NCD);
		assessmentDTO.setTemperature(bpLogDTO.getTemperature());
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
		encounterDetailsDTO.setProvenance(constructProvenanceDTO(bpLogDTO));
		return encounterDetailsDTO;
	}

	/**
	 * Construct the provenance details using bp log details
	 *
	 * @param bpLogDTO bp log details
	 * @return ProvenanceDTO
	 */
	private ProvenanceDTO constructProvenanceDTO(BpLogDTO bpLogDTO) {
		ProvenanceDTO provenanceDTO = new ProvenanceDTO();
		provenanceDTO.setOrganizationId(bpLogDTO.getAssessmentOrganizationId());
		return provenanceDTO;
	}

	/**
	 * Construct the bio metrics details using bp log details
	 *
	 * @param bpLogDTO bp log details
	 * @return BioMetricsDTO
	 */
	private BioMetricsDTO constructBioMetricsDTO(BpLogDTO bpLogDTO) {
		BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();
		bioMetricsDTO.setHeight(bpLogDTO.getHeight());
		bioMetricsDTO.setWeight(bpLogDTO.getWeight());
		bioMetricsDTO.setBmi(bpLogDTO.getBmi());
		bioMetricsDTO.setBmiCategory(bpLogDTO.getBmiCategory());
		return bioMetricsDTO;
	}

	/**
	 * {@inheritDoc}
	 */
	public PatientBpLogsDTO getPatientBpLogsWithSymptoms(RequestDTO requestData) {
		Logger.logInfo("In BpLogServiceImpl, get patient bp log value with symptoms");
		if (Objects.isNull(requestData.getMemberId())) {
			throw new DataNotFoundException(3000);
		}
		return fhirServiceApiInterface.getBpLogList(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestData);
	}
}
