package com.mdtlabs.coreplatform.spiceservice.patientpsychology.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
	
	public static final String GET_PATIENT_PSYCHOLOGY_BY_IDS = "select psychology from PatientPsychology as psychology where psychology.id in (:psychologyIds) and psychology.patientTrackId = :patientTrackId and psychology.isDeleted=false";
    
	public static final String GET_PATIENT_PSYCHOLOGY_COUNT = "select count(id) from PatientPsychology as psychology where psychology.isDeleted=false and psychology.assessedBy is not null and psychology.isViewed=false and psychology.patientTrackId=:patientTrackId";
	public static final String GET_PATIENT_PSYCHOLOGY_UNREVIEW_COUNT = "select count(id) from PatientPsychology as psychology where psychology.isDeleted=false and psychology.assessedBy is null and psychology.patientTrackId=:patientTrackId";

	public static final String GET_PATIENT_PSYCHOLOGY_LIST = "select psychology from PatientPsychology as psychology where psychology.patientTrackId=:patientTrackId AND "
			+ "(:isPsychologyHistoryRequired is null or psychology.assessedBy is not null) AND (:isPsychologist is null or psychology.assessedBy is null) AND (:isViewed is null or psychology.isViewed=:isViewed) AND psychology.tenantId=:tenantId AND psychology.isDeleted=false order by psychology.updatedBy desc";

	public static final String GET_PSYCHOLOGY_COUNT = "select count(id) from PatientPsychology as psychology where psychology.isDeleted=false and psychology.assessedBy is not null and psychology.isViewed=false and psychology.patientTrackId=:patientTrackId";

	/**
     * <p>
     * This method used to get Patient Psychology using List of ids.
     * </p>
     * 
     * @param psychologyIds
     * @return List of PatientPsychology Entity
     */
    @Query(value = GET_PATIENT_PSYCHOLOGY_BY_IDS)
    public List<PatientPsychology> getPatientPsychologyByIds(
            @Param("psychologyIds") List<Long> psychologyIds,
            @Param("patientTrackId") Long patientTrackId);
    
    /**
     * <p>
     * This method used to get Patient Psychology review count .
     * </p>
     * 
     * @param patientTrackId
     * @return int count
     */
    @Query(value = GET_PATIENT_PSYCHOLOGY_COUNT)
    public int getPatientPsychologyReviewedCount(@Param("patientTrackId") Long patientTrackId);

	/**
	 * <p>
	 * This method used to get Patient Psychology unreview count .
	 * </p>
	 *
	 * @param patientTrackId
	 * @return int count
	 */
	@Query(value = GET_PATIENT_PSYCHOLOGY_UNREVIEW_COUNT)
	public int getPatientPsychologyUnreviewedCount(@Param("patientTrackId") Long patientTrackId);

	/**
	 * <p>
	 * Gets Patient Psychology by patientTrackId and tenantId
	 * </p>
	 * 
	 * @param patientTrackId
	 * @param tenantId
	 * @param isPsychologyHistoryRequired
	 * @param isPsychologist
	 * @param isViewed
	 * @return List of PatientPsychology Entity
	 */
	@Query(value = GET_PATIENT_PSYCHOLOGY_LIST)
	public List<PatientPsychology> getPatientPsychologyList(@Param("patientTrackId") Long patientTrackId,
			@Param("tenantId") Long tenantId, @Param("isPsychologyHistoryRequired") Boolean isPsychologyHistoryRequired,
			@Param("isPsychologist") Boolean isPsychologist, @Param("isViewed") Boolean isViewed);

	/**
	 * <p>
	 * This method used to get patient psychology review count.
	 * </p>
	 *
	 * @param patientTrackId
	 * @return int count
	 */
	@Query(value = GET_PSYCHOLOGY_COUNT)
	public int getPsychologyReviewedCount(@Param("patientTrackId") Long patientTrackId);

	/**
	 * <p>
	 * Get list of Patient Psychology by patientTracker.
	 * </p>
	 *
	 * @param patientTrackId - patient track id
	 * @return PatientPsychology entity
	 */
	public List<PatientPsychology> findByPatientTrackId(long patientTrackId);
}
