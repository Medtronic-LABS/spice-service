package com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddy;

/**
 * <p>
 * This class is a repository class to perform operation on Rx Buddy.
 * </p>
 *
 * @author John Kennedy created on Apr 04, 2025
 */
@Repository
public interface RxBuddyRepository extends JpaRepository<RxBuddy, Long> {

    String GET_RX_BUDDY_BY_VILLAGE_AND_MEMBER_ID = "SELECT rxBuddy FROM RxBuddy rxBuddy " +
            "LEFT JOIN FETCH rxBuddy.followUps followUp " +
            "WHERE (:villageIds IS NULL OR rxBuddy.villageId IN :villageIds) " +
            " and (cast(:lastSyncTime as Date) is null OR (rxBuddy.updatedAt > :lastSyncTime))" +
            " and (cast(:currentSyncTime as Date) is null OR (rxBuddy.updatedAt <= :currentSyncTime))" +
            "And (cast(:isActive as Boolean) is null OR (rxBuddy.isActive = :isActive))";

    /**
     * Find a List of Rx Buddy by Village ids and cut off date
     *
     * @param villageIds         - Village Ids
     * @return List<CommunityProfile>
     */
    @Query(value = GET_RX_BUDDY_BY_VILLAGE_AND_MEMBER_ID)
    List<RxBuddy> findByVillageIds(@Param(Constants.VILLAGE_IDS) List<String> villageIds,
                                            @Param(Constants.LAST_SYNC_TIME) Date lastSyncTime,
                                            @Param(Constants.CURRENT_SYNC_TIME) Date currentSyncTime,
                                            @Param(Constants.IS_ACTIVE) Boolean isActive );

    RxBuddy findByPatientMemberIdAndIsDeletedFalseAndIsActiveTrue(@Param(Constants.PATIENT_MEMBER_ID) String memberId);

}
