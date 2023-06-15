package com.mdtlabs.coreplatform.spiceservice.patient.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mdtlabs.coreplatform.common.model.entity.spice.PatientPregnancyDetails;

/**
 * <p>
 * This interface handles the connection between service layer and database and
 * is responsible for database operations for PatientPregnancyDetails entity.
 * </p>
 *
 * @author Niraimathi S created on Feb 08, 2023
 */
public interface PatientPregnancyDetailsRepository extends JpaRepository<PatientPregnancyDetails, Long> {
	
    /**
     * <p>
     * This method gets the entity using patientTrackId and isDeleted.
     * </p>
     *
     * @param patientTrackId PatientTrack Id
     * @param isDeleted      isDeleted field
     * @return PatientPregnancyDetails Entity.
     */
    PatientPregnancyDetails findByPatientTrackIdAndIsDeleted(Long patientTrackId, Boolean isDeleted);

    /**
     * <p>
     * Finds PatientPregnancyDetails by its id and isDeleted field.
     * </p>
     *
     * @param patientPregnancyId patientPregnancyId
     * @param isDeleted          isDeleted field.
     * @return PatientPregnancyDetails Entity.
     */
    PatientPregnancyDetails findByIdAndIsDeleted(Long patientPregnancyId, Boolean isDeleted);
    
    /**
     * <p>
     * Get list of PatientPregnancyDetails by patientTracker.
     * </p>
     *
     * @param patientTrackId - patient track id
     * @return PatientPregnancyDetails entity
     */

    public List<PatientPregnancyDetails> findBypatientTrackId(long patientTrackId);

    /**
     * <p>
     * Find the latest patient pregnancy details.
     * </p>
     *
     * @param patientTrackerId patient tracker id.
     * @param isLatest latest status to find the details.
     * @param isDeleted non deleted details.
     * @return PatientPregnancyDetails Entity.
     * @author Sharveshkumar Pachamuthu
     */
    public PatientPregnancyDetails findByPatientTrackIdAndIsLatestAndIsDeleted(Long patientTrackerId, Boolean isLatest,
                                                                                 Boolean isDeleted);
}

