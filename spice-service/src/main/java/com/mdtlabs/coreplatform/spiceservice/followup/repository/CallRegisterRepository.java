package com.mdtlabs.coreplatform.spiceservice.followup.repository;

import java.util.Date;
import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;

/**
 * <p>
 * This class is a repository class to perform operation on Call Register repositories
 * </p>
 *
 * @author Yogeshwaran Mohan created on Mar 26, 2024
 */
@Repository
public interface CallRegisterRepository extends JpaRepository<CallRegister, Long> {

    String GET_CALL_REGISTER_BY_VILLAGE_IDS = "FROM CallRegister as callRegister where" +
            " (COALESCE(:villageIds) is null OR (callRegister.villageId in (:villageIds)))" +
            " and ((callRegister.type = 'HH_VISIT' and callRegister.nextVisitDate < :householdVisitDate)" +
            " or (callRegister.type = 'REFERRED' and callRegister.encounterDate < :referralDate)" +
            " or (callRegister.type = 'MEDICAL_REVIEW' and callRegister.nextVisitDate < :medicalReviewDate))" +
            " and (cast(:lastSyncTime as Date) is null OR (callRegister.updatedAt > :lastSyncTime))" +
            " and (cast(:currentSyncTime as Date) is null OR (callRegister.updatedAt <= :currentSyncTime))" +
            " and (cast(:isCompleted as Boolean) is null OR (callRegister.isCompleted = :isCompleted))" +
            " and callRegister.isDeleted=false";

    /**
     * Find a CallRegister by id
     *
     * @param id - Id
     * @return CallRegister
     */
    CallRegister findByIdAndIsDeletedFalse(Long id);

    /**
     * Find a List of CallRegister by Village ids and cut off date
     *
     * @param villageIds         - Village Ids
     * @param householdVisitDate - Household Visit Date
     * @param referralDate       - Referral Date
     * @param medicalReviewDate  - Medical Review Date
     * @param isCompleted        - Is completed
     * @return List<CallRegister>
     */
    @Query(value = GET_CALL_REGISTER_BY_VILLAGE_IDS)
    List<CallRegister> findByVillageIds(@Param(Constants.VILLAGE_IDS) List<String> villageIds,
                                        @Param(Constants.HOUSEHOLD_VISIT_DATE) Date householdVisitDate,
                                        @Param(Constants.REFERRAL_DATE) Date referralDate,
                                        @Param(Constants.MEDICAL_REVIEW_DATE) Date medicalReviewDate,
                                        @Param(Constants.LAST_SYNC_TIME) Date lastSyncTime,
                                        @Param(Constants.CURRENT_SYNC_TIME) Date currentSyncTime,
                                        @Param(Constants.IS_COMPLETED) Boolean isCompleted);

    /**
     * Find a List of CallRegister by Encounter types
     *
     * @param memberId      - Member Id
     * @param encounterType - Encounter type
     * @param type          - List of Appointment type
     * @param isCompleted   - Is completed
     * @return List<CallRegister>
     */
    List<CallRegister> findByMemberIdAndEncounterTypeAndTypeInAndIsCompletedAndIsDeletedFalse(String memberId, String encounterType,
                                                                                              List<AppointmentType> type, Boolean isCompleted);

    /**
     * Find a List of CallRegister by memberId
     *
     * @param memberId    - Member Id
     * @param isCompleted - Is completed
     * @return List<CallRegister>
     */
    List<CallRegister> findByMemberIdAndIsCompletedAndIsDeletedFalse(String memberId, Boolean isCompleted);

}
