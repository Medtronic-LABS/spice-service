package com.mdtlabs.coreplatform.spiceservice.patient.repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * <p>
 * This class is a repository class to perform operation on Patient status repositories
 * </p>
 *
 * @author Praveen created on Apr 23, 2025
 */
public interface PatientStatusRepository extends JpaRepository<PatientStatus, Long> {

    /**
     * Find a List of patient status by member ID, encounter type and patient status
     *
     * @param memberId        - Member ID
     * @param encounterTypes  - List of Encounter type
     * @param patientStatuses - List of patient status
     * @return List<PatientStatus>
     */
    List<PatientStatus> findByMemberIdAndEncounterTypeInAndPatientStatusInAndIsActiveTrueAndIsDeletedFalse(
            String memberId, List<String> encounterTypes, List<String> patientStatuses);

    /**
     * Find a List of patient status by member ID, encounter name
     *
     * @param memberId      - Member ID
     * @param encounterName - Encounter Name
     * @return PatientStatus
     */
    PatientStatus findByMemberIdAndEncounterNameAndIsActiveTrueAndIsDeletedFalse(
            String memberId, String encounterName);

    /**
     * Find a List of patient status by member ID
     *
     * @param memberId - Member ID
     * @return List<PatientStatus>
     */
    List<PatientStatus> findByMemberIdAndIsActiveTrueAndIsDeletedFalseOrderByLastUpdatedDesc(String memberId);

}
