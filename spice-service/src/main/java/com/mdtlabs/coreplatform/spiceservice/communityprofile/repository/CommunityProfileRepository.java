package com.mdtlabs.coreplatform.spiceservice.communityprofile.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.model.CommunityProfile;

/**
 * <p>
 * This class is a repository class to perform operation on Community Profile repositories
 * </p>
 *
 * @author John Kennedy created on Feb 19, 2025
 */
@Repository
public interface CommunityProfileRepository extends JpaRepository<CommunityProfile, Long> {

    String GET_COMMUNITY_PROFILE_BY_VILLAGE_IDS = "FROM CommunityProfile as communityProfile where" +
            " (:villageIds IS NULL OR communityProfile.villageId IN :villageIds) " +
            " and (cast(:lastSyncTime as Date) is null OR (communityProfile.updatedAt > :lastSyncTime))" +
            " and (cast(:currentSyncTime as Date) is null OR (communityProfile.updatedAt <= :currentSyncTime))" +
            " AND communityProfile.isActive = true" +
            " AND communityProfile.isDeleted = false";


    /**
     * Find a Community Profile by id
     *
     * @param id - community profile Id
     * @return CommunityProfile
     */
    CommunityProfile findByIdAndIsDeletedFalse(Long id);

    /**
     * Find a List of Community Profile by Village ids and cut off date
     *
     * @param villageIds         - Village Ids
     * @return List<CommunityProfile>
     */
    @Query(value = GET_COMMUNITY_PROFILE_BY_VILLAGE_IDS)
    List<CommunityProfile> findByVillageIds(@Param(Constants.VILLAGE_IDS) List<String> villageIds,
                                        @Param(Constants.LAST_SYNC_TIME) Date lastSyncTime,
                                        @Param(Constants.CURRENT_SYNC_TIME) Date currentSyncTime);
}
