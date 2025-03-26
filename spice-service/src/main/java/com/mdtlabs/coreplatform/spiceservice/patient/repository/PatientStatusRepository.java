package com.mdtlabs.coreplatform.spiceservice.patient.repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PatientStatusRepository extends JpaRepository<PatientStatus, Long> {

    String GET_PATIENT_STATUS_BY_MEMBERID = "FROM PatientStatus as patientStatus where " +
            "patientStatus.memberId = :memberId AND " +
            "(patientStatus.category is null OR patientStatus.category LIKE CONCAT('%',CAST(:category AS text),'%'))";

    /**
     * <p>
     * Get patient status by memberid and category.
     * </p>
     *
     * @param memberId - Patient reference
     * @param category - category value
     * @return List<PatientStatus>
     */
    @Query(value = GET_PATIENT_STATUS_BY_MEMBERID)
    List<PatientStatus> findByMemberIdAndCategory(@Param(Constants.MEMBER_ID) String memberId, @Param(Constants.CATEGORY) String category);

    /**
     * <p>
     * Get patient status by memberid.
     * </p>
     *
     * @param memberId - Patient reference
     * @return List<PatientStatus>
     */
    List<PatientStatus> findByMemberIdAndType(String memberId, String ticketType);
}
