package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.CounselorAssessmentDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ReviewerDetailsDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.repository.PatientPsychologyRepository;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.PatientPsychologyService;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;

/**
 * <p>
 * This class implements the Patient Psychology Service interface and contains
 * actual business logic to perform operations on Patient Psychology entity.
 * </p>
 *
 * @author Jeyaharini T A created on June 06, 2023
 */
@Service
public class PatientPsychologyServiceImpl implements PatientPsychologyService {

	@Autowired
	private PatientPsychologyRepository patientPsychologyRepository;

	@Autowired
	private UserApiInterface userApiInterface;

	@Autowired
	private PatientTrackerService patientTrackerService;
	
	@Autowired
	private PatientTreatmentPlanService patientTreatmentPlanService;

	/**
	 * {@inheritDoc}
	 */
	public List<PatientPsychology> addPatientPsychology(PatientPsychologyRequestDTO request) {
		Long patientTrackId = request.getPatientTrackId();
		Long patientVisitId = request.getPatientVisitId();
		if (Objects.isNull(patientTrackId) || Objects.isNull(patientVisitId)
			    || (patientTrackId <= Constants.LONG_ZERO || patientVisitId <= Constants.LONG_ZERO)) {
			throw new DataNotAcceptableException(1502);
		}
		List<PatientPsychology> patientPsychologyList = new ArrayList<>();
		PatientPsychology commonPatientPsychology = new PatientPsychology();
		commonPatientPsychology.setPatientTrackId(patientTrackId);
		commonPatientPsychology.setPatientVisitId(patientVisitId);
		if(!Objects.isNull(request.getClinicianNotes()) && !request.isCounselor()) {
		    for (String clinicianNote : request.getClinicianNotes()) {
			    PatientPsychology patientPsychology = new PatientPsychology();
				patientPsychology.setPatientTrackId(patientTrackId);
				patientPsychology.setPatientVisitId(patientVisitId);
			    patientPsychology.setReferredBy(UserContextHolder.getUserDto().getId());
			    patientPsychology.setReferredDate(request.getReferredDate());
			    patientPsychology.setClinicianNote(clinicianNote);
			    patientPsychologyList.add(patientPsychology);
			}
		}	
		if(request.isCounselor()) {
			commonPatientPsychology.setAssessedBy(UserContextHolder.getUserDto().getId());
			commonPatientPsychology.setAssessedDate(new Date());
			commonPatientPsychology.setCounselorAssessment(request.getCounselorAssessment());
			patientPsychologyList.add(commonPatientPsychology);
		}
		List<PatientPsychology> patientPsychologies = patientPsychologyRepository.saveAll(patientPsychologyList);
		updatePatientTracker(patientTrackId, request.getRoleName(), Boolean.TRUE);
		return patientPsychologies;
	}

	/**
	 * {@inheritDoc}
	 */
	public List<PatientPsychologyResponseDTO> getPatientPsychologyList(PatientPsychologyRequestDTO request) {
		if (Objects.isNull(request.getPatientTrackId()) || request.getPatientTrackId() <= Constants.ZERO) {
			throw new DataNotAcceptableException(1256);
		}
		
		if (Objects.isNull(request.getTenantId()) || request.getTenantId() <= Constants.ZERO) {
			throw new DataNotAcceptableException(20006);
		}

		Set<Long> userIds = new HashSet<>();
		Boolean isPsychologyHistoryRequired = null;
		Boolean isCounselor = null;
		if (request.isCounselorHistoryRequired()) {
			isPsychologyHistoryRequired = true;
		} else if (request.isCounselor()) {
			isCounselor = true;
		}
		List<PatientPsychology> patientPsychologyList = patientPsychologyRepository.getPatientPsychologyList(
				request.getPatientTrackId(), request.getTenantId(), isPsychologyHistoryRequired, isCounselor, null);

		patientPsychologyList.stream().forEach(
				psychology -> Collections.addAll(userIds, psychology.getAssessedBy(), psychology.getReferredBy()));
		if (userIds.contains(null)) {
			userIds.remove(null);
		}
		Map<Long, UserDTO> userMap = userApiInterface
				.getUsers(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), userIds).getBody();
		List<PatientPsychologyResponseDTO> patientPsychologyReponseList = new ArrayList<>();
		if (!patientPsychologyList.isEmpty() && Objects.nonNull(userMap)) {
			patientPsychologyReponseList = constructCreatePsychologyDTO(patientPsychologyList, userMap);
		}
		return patientPsychologyReponseList;
	}

	/**
	 * <p>
	 * This method to construct create DTO object for patient psychology.
	 * </p>
	 * 
	 * @param patientPsychologyList
	 * @param userMap
	 * @return List of PatientPsychologyResponseDTO
	 */
	private List<PatientPsychologyResponseDTO> constructCreatePsychologyDTO(
			List<PatientPsychology> patientPsychologyList, Map<Long, UserDTO> userMap) {
		List<PatientPsychologyResponseDTO> patientPsychologies = new ArrayList<>();
		for (PatientPsychology patientPsychology : patientPsychologyList) {
			PatientPsychologyResponseDTO psychologyResponse = new PatientPsychologyResponseDTO();
			psychologyResponse.setId(patientPsychology.getId());
			psychologyResponse.setReferredDate(patientPsychology.getReferredDate());
			psychologyResponse.setAssessedDate(patientPsychology.getAssessedDate());
			psychologyResponse.setClinicianNote(patientPsychology.getClinicianNote());
			psychologyResponse.setCounselorAssessment(patientPsychology.getCounselorAssessment());
			
			if (!Objects.isNull(patientPsychology.getAssessedBy())) {
				UserDTO assessedBy = userMap.get(patientPsychology.getAssessedBy());
				psychologyResponse
						.setAssessedBy(new ReviewerDetailsDTO(assessedBy.getFirstName(), assessedBy.getLastName()));
			}
			if (!Objects.isNull(patientPsychology.getReferredBy())) {
			    UserDTO referredBy = userMap.get(patientPsychology.getReferredBy());
			    psychologyResponse
				    	.setReferredBy(new ReviewerDetailsDTO(referredBy.getFirstName(), referredBy.getLastName()));
			}
			patientPsychologies.add(psychologyResponse);
		}
		return patientPsychologies;
	}

	/**
	 * {@inheritDoc}
	 */
	public List<PatientPsychology> updatePatientPsychology(PatientPsychologyRequestDTO patientPsyhcologyRequestDTO) {
		if (Objects.isNull(patientPsyhcologyRequestDTO)) {
			throw new SpiceValidation(1454);
		}
		Long patientTrackId = patientPsyhcologyRequestDTO.getPatientTrackId();
		if (Objects.isNull(patientTrackId)
				|| Objects.isNull(patientPsyhcologyRequestDTO.getPatientVisitId())
				|| patientTrackId <= Constants.ZERO
				|| patientPsyhcologyRequestDTO.getPatientVisitId() <= Constants.ZERO) {
			throw new DataNotAcceptableException(1502);
		}

		boolean isInvalidPsychologyAssessment = patientPsyhcologyRequestDTO.getCounselorAssessments().stream()
				.anyMatch(counselorAssessment -> Objects.isNull(counselorAssessment.getCounselorAssessment()));
		if (isInvalidPsychologyAssessment) {
			throw new DataNotAcceptableException(1451);
		}
		List<PatientPsychology> updatedPatientPsychologyList = constructUpdatePsychologyDTO(
				patientPsyhcologyRequestDTO);
		List<PatientPsychology> patientPsychologies = patientPsychologyRepository.saveAll(updatedPatientPsychologyList);
		if(Constants.ZERO >= patientPsychologyRepository.getPatientPsychologyUnreviewedCount(patientTrackId)) {
			updatePatientTracker(patientTrackId, null, Boolean.FALSE);
		}
		return patientPsychologies;
	}

	/**
	 * <p>
	 * This method to construct update DTO object for patient psychology.
	 * </p>
	 * 
	 * @param PatientPsychologyRequestDTO
	 * @return List of PatientPsychology
	 */
	private List<PatientPsychology> constructUpdatePsychologyDTO(
			PatientPsychologyRequestDTO patientPsychologyRequestDTO) {
		List<Long> ids = patientPsychologyRequestDTO.getCounselorAssessments().stream().map(CounselorAssessmentDTO::getId).toList();
		Map<Long, CounselorAssessmentDTO> updatedRequest = new HashMap<>();
		for (CounselorAssessmentDTO counselorAssessment : patientPsychologyRequestDTO.getCounselorAssessments()) {
			updatedRequest.put(counselorAssessment.getId(), counselorAssessment);
		}

		List<PatientPsychology> patientPsychologyList = patientPsychologyRepository.getPatientPsychologyByIds(ids,
				patientPsychologyRequestDTO.getPatientTrackId());
		List<PatientPsychology> updatedPatientPsychologyList = new ArrayList<>();
		for (PatientPsychology patientPsychology : patientPsychologyList) {
			CounselorAssessmentDTO counselorAssessmentDTO = updatedRequest.get(patientPsychology.getId());
			patientPsychology.setPatientVisitId(patientPsychologyRequestDTO.getPatientVisitId());
			patientPsychology.setAssessedBy(UserContextHolder.getUserDto().getId());
			patientPsychology.setAssessedDate(new Date());
			patientPsychology.setCounselorAssessment(counselorAssessmentDTO.getCounselorAssessment());
			updatedPatientPsychologyList.add(patientPsychology);
		}
		return updatedPatientPsychologyList;
	}

	/**
	 * {@inheritDoc}
	 */
	public void removePatientPsychology(PatientPsychology patientPsychology) {
		if (Objects.isNull(patientPsychology.getId()) || patientPsychology.getId() <= Constants.LONG_ZERO) {
			throw new DataNotAcceptableException(20041);
		}
		if (Objects.isNull(patientPsychology.getPatientVisitId()) ||  (patientPsychology.getPatientVisitId() <= Constants.LONG_ZERO)) {
			throw new DataNotAcceptableException(1508);
		}
		PatientPsychology existingPatientPsychology = patientPsychologyRepository.findById(patientPsychology.getId())
				.orElseThrow(() -> new DataNotFoundException(20040));
		existingPatientPsychology.setDeleted(Constants.BOOLEAN_TRUE);
		existingPatientPsychology.setPatientVisitId(patientPsychology.getPatientVisitId());
		updatePatientTracker(patientPsychology.getPatientTrackId(), Constants.EMPTY, null);
		patientPsychologyRepository.save(existingPatientPsychology);
	}

	/**
	 * {@inheritDoc}
	 */
	public int getPsychologyReviewedCount(Long patientTrackId) {
		return patientPsychologyRepository.getPsychologyReviewedCount(patientTrackId);
	}
	
	/**
	 * Updates patientTracker for psychological assessment, last and next medical review dates
	 * 
	 * @param id
	 * @param roleName
	 * @param psychologicalAssessment
	 */
	private void updatePatientTracker(long id, String roleName, Boolean psychologicalAssessment) {	
		PatientTracker patientTracker = patientTrackerService.getPatientTrackerById(id);
		if(!Objects.isNull(psychologicalAssessment)) {
		    patientTracker.setPsychologicalAssessment(psychologicalAssessment);
		}
		if (!Objects.isNull(roleName) && !Constants.ROLE_COUNSELOR.equalsIgnoreCase(roleName)) {
		    Date nextMedicalReviewDate = patientTreatmentPlanService.getNextFollowUpDate(id,
		    	       Constants.FREQUENCY_MEDICAL_REVIEW);
		    patientTracker.setLastReviewDate(new Date());
		    if (!Objects.isNull(nextMedicalReviewDate)) {
		        patientTracker.setNextMedicalReviewDate(nextMedicalReviewDate);
		    }	
		}
		patientTrackerService.addOrUpdatePatientTracker(patientTracker);
	}
}
