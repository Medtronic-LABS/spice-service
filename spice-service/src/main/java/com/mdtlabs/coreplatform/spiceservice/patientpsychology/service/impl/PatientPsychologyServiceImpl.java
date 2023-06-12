package com.mdtlabs.coreplatform.spiceservice.patientpsychology.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientPsychologyRequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;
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

}
