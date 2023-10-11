package com.mdtlabs.coreplatform.spiceservice.patientlabtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLabTestResult;

import java.util.List;

/**
 * <p>
 * This repository class is responsible for communication between database and server side.
 * </p>
 *
 * @author Niraimathi S created on Jun 30, 2022
 */
public interface PatientLabTestResultRepository extends JpaRepository<PatientLabTestResult, Long> {
	
    public static final String GET_PATIENT_LAB_TESTS = "from PatientLabTestResult as pt "
            + "where pt.patientLabTestId in (:patientLabTestId) AND pt.isDeleted = :isDeleted "
            + "order by pt.patientLabTestId asc";
    
    /**
     * <p>
     * This method is used for finding PatientLabTestResults based on PatientLabTestId, isDeleted and tenantId.
     * </p>
     *
     * @param patientLabTestId PatientLabTest Id
     * @param isDeleted isDeleted field
     * @param tenantId tenantId
     * @return List of PatientLabTestResults.
     */
    List<PatientLabTestResult> findAllByPatientLabTestIdAndIsDeletedAndTenantId(Long patientLabTestId,
        Boolean isDeleted, Long tenantId);
    
    
    /**
     * <p>
     * Get list of PatientLabTestResult by patientTracker.
     * </p>
     *
     * @param patientTrackId - patient track id
     * @return PatientLabTestResult entity
     */
    public List<PatientLabTestResult> findByPatientTrackIdAndIsDeleted(long patientTrackId, boolean isDeleted);

    /**
     * <p>
     * Get list of PatientLabTestResult by patientTracker.
     * </p>
     *
     * @param patientTrackId - patient track id
     * @return PatientLabTestResult entity
     */
    public List<PatientLabTestResult> findBypatientTrackId(long patientTrackId);

    /**
     * <p>
     * Get patient lab test result by patient lab test id.
     * </p>
     * @param id
     * @return PatientLabTestResult entity
     */
    public List<PatientLabTestResult> findAllByPatientLabTestId(Long id);

    /**
     * Get list of patient lab test result by labtestId.
     * @param patientLabTestId - Holds patient lab test id.
     * @param isDeleted - Holds true or false.
     * @return Return list of patientLabTestResult.
     */
    @Query(value = GET_PATIENT_LAB_TESTS)
    public List<PatientLabTestResult>  getPatientLabTests(@Param("patientLabTestId") List<Long> patientLabTestId,
            @Param("isDeleted") Boolean isDeleted);
}
