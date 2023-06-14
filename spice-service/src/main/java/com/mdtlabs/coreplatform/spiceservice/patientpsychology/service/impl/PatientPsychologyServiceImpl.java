package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.ReviewerDetailsDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.UserApiInterface;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.repository.PatientPsychologyRepository;
import com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.PatientPsychologyService;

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

	/**
	 * {@inheritDoc}
	 */
	public List<PatientPsychology> addPatientPsychology(PatientPsychologyRequestDTO request) {
		if (Objects.isNull(request.getPatientTrackId())) {
			throw new DataNotAcceptableException(1256);
		}
		List<PatientPsychology> patientPsychologyList = new ArrayList<>();
		PatientPsychology patientPsychology;
		for (String clinicianNote : request.getClinicianNotes()) {
			patientPsychology = new PatientPsychology();
			patientPsychology.setPatientTrackId(request.getPatientTrackId());
			patientPsychology.setPatientVisitId(request.getPatientVisitId());
			patientPsychology.setClinicianNote(clinicianNote);
			patientPsychology.setReferredBy(UserContextHolder.getUserDto().getId());
			patientPsychology.setReferredDate(request.getReferredDate());

			if (request.isCounselor()) {
				patientPsychology.setAssessedBy(UserContextHolder.getUserDto().getId());
				patientPsychology.setAssessedDate(new Date());
				patientPsychology.setCounselorAssessment(request.getCounselorAssessment());
			}
			patientPsychologyList.add(patientPsychology);
		}
		return patientPsychologyRepository.saveAll(patientPsychologyList);
	}

	/**
	 * {@inheritDoc}
	 */
	public List<PatientPsychologyResponseDTO> getPatientPsychologyList(PatientPsychologyRequestDTO request) {
		if (Objects.isNull(request.getPatientTrackId())) {
			throw new DataNotAcceptableException(1256);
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
			UserDTO referredBy = userMap.get(patientPsychology.getReferredBy());
			if (!Objects.isNull(patientPsychology.getAssessedBy())) {
				UserDTO assessedBy = userMap.get(patientPsychology.getAssessedBy());
				psychologyResponse
						.setAssessedBy(new ReviewerDetailsDTO(assessedBy.getFirstName(), assessedBy.getLastName()));
			}
			psychologyResponse
					.setReferredBy(new ReviewerDetailsDTO(referredBy.getFirstName(), referredBy.getLastName()));
			patientPsychologies.add(psychologyResponse);
		}
		return patientPsychologies;
	}

}
