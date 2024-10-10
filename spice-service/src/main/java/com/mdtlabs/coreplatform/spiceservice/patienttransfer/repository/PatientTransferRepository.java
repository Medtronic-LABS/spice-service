package com.mdtlabs.coreplatform.spiceservice.patienttransfer.repository;

import feign.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientTransfer;
import com.mdtlabs.coreplatform.commonservice.common.model.enumeration.PatientTransferStatus;

/**
 * <p>
 * PatientTransferRepository is a Java interface defining a repository for the PatientTransfer entity.
 * It extends two other repository interfaces, JpaRepository
 * which provide basic CRUD operations and pagination/sorting functionality respectively.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created at Oct 09 2024
 */
@Repository
public interface PatientTransferRepository extends JpaRepository<PatientTransfer, Long> {

    PatientTransfer findByIdAndIsDeleted(long id, boolean isDeleted);

    String GET_PATIENT_TRANSFER = "select patientTransfer from PatientTransfer as patientTransfer ";

    String GET_PATIENT_TRANSFER_BY_PATIENT_TRACKER_AND_STATUS = GET_PATIENT_TRANSFER
            + "where patientTransfer.isDeleted = false and patientTransfer.transferStatus = :transferStatus and patientTransfer.patientFhirId = :patientFhirId";

    /**
     * <p>
     * Get PatientTransfer by patient.
     * </p>
     *
     * @param patientFhirId - Patient reference
     * @return PatientTransfer entity
     */
    @Query(value = GET_PATIENT_TRANSFER_BY_PATIENT_TRACKER_AND_STATUS)
    PatientTransfer findByPatientTrackIdAndTransferStatus(@Param("patientFhirId") String patientFhirId,
                                                          @Param("transferStatus") PatientTransferStatus transferStatus);
}
