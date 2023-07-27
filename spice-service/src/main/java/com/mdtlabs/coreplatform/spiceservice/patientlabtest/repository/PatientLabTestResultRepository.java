package com.mdtlabs.coreplatform.spiceservice.patientlabtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;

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
}
