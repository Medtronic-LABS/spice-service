package com.mdtlabs.coreplatform.spiceservice.devicedetails.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.DeviceDetails;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the user module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on Nov 2026
 */
@Repository
public interface DeviceDetailsRepository extends JpaRepository<DeviceDetails, Long> {


    /**
     * Retrieves the latest device details row for the reference ID. Rows are inserted on every login and
     * older ones are deactivated, so the row is looked up regardless of its active flag: data encrypted
     * under an older reference ID must stay readable.
     *
     * @param refId The reference ID associated with the device.
     * @return the latest matching {@link DeviceDetails}, or null if none exists.
     */
    DeviceDetails findFirstByRefIdAndIsDeletedFalseOrderByIdDesc(String refId);

    /**
     * Marks every active row of the user inactive (device binding keeps one active row per user).
     *
     * @param userId The user whose rows are retired.
     * @return the number of rows deactivated
     */
    @Modifying
    @Query("UPDATE DeviceDetails d SET d.isActive = false, d.updatedAt = CURRENT_TIMESTAMP "
            + "WHERE d.userId = :userId AND d.isActive = true AND d.isDeleted = false")
    int deactivateActiveByUserId(@Param("userId") Long userId);

    /**
     * The user's active, non-deleted device rows (at most one, enforced by a unique index).
     */
    List<DeviceDetails> findByUserIdAndIsActiveTrueAndIsDeletedFalse(Long userId);

    /**
     * Whether the device is active for a user other than the given one. The device id is compared
     * case-insensitively.
     */
    boolean existsByDeviceIdIgnoreCaseAndIsActiveTrueAndIsDeletedFalseAndUserIdNot(String deviceId, Long userId);
}
