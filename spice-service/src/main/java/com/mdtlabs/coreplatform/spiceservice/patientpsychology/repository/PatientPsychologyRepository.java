package com.mdtlabs.coreplatform.spiceservice.patientpsychology.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPsychology;

/**
 * <p>
 * This is the repository class for communication link between the server and
 * database. This class is used to perform all the Patient Nutrition Lifestyle
 * actions in database. By default, value for the annotation - nativeQuery is
 * FALSE (@nativeQuery) and acts like an HQL query. If nativeQuery is explicitly
 * mentioned TRUE, its acts like an SQL query.
 * </p>
 *
 * @author Jeyaharini T A created on Jun, 06 2023
 */
@Repository
public interface PatientPsychologyRepository extends JpaRepository<PatientPsychology, Long> {
	
}