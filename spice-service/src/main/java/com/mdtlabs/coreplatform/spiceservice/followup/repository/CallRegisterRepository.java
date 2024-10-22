package com.mdtlabs.coreplatform.spiceservice.followup.repository;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    String GET_CALL_REGISTER_BY_VILLAGE_ID = "select cr.patient_id as patientId, cr.patient_status as patientStatus, " +
            "cr.is_completed as completed, cr.created_by as createdBy, cr.updated_by as updatedBy, cr.attempts as attempts ,cr" +
            ".encounter_type as encounterType, cr.visits as visits, cr.type as type , uv.user_id as " +
            "chwId, uv.village_id as villageId from " +
            "call_register cr join user_village uv on cr.village_id = cast(uv.village_id as text) AND cr.is_completed = false where" +
            " (COALESCE(:villageIds) is null OR (cr.village_id in (:villageIds))) " +
            "and (cast(:startDate as Date) is null OR ((cr.type = 'HH_VISIT' and cr.next_visit_date >= :startDate " +
            "and cr.next_visit_date <= :endDate) or (cr.type = 'REFERRED' and cr.encounter_date + INTERVAL '2 " +
            "days' >= :startDate " +
            "and cr.encounter_date + INTERVAL '2 days' <= :endDate) or (cr.type = 'MEDICAL_REVIEW' and " +
            "cr.next_visit_date >= :startDate " + "and cr.next_visit_date <= :endDate))) " +
            "and cr.type in (:appointmentTypes)";

    String GET_CALL_REGISTER_DETAILS_BY_VILLAGE_ID = "select cr.patient_id as patientId, cr.patient_status as " +
            "patientStatus, cr.is_completed as completed, cr.created_by as createdBy, cr.updated_by as updatedBy, " +
            "cr.attempts as attempts ,cr.encounter_type as encounterType, cr.visits as visits, cr.type as type , uv.user_id as " +
            "chwId, uv.village_id as villageId from " +
            "call_register cr join user_village uv on cr.village_id = cast(uv.village_id as text) " +
            "join call_register_detail crd on crd.call_register_id = cr.id where" +
            " (COALESCE(:villageIds) is null OR (cr.village_id in (:villageIds)))" +
            " and (cast(:startDate as Date) is null OR " +
            "(crd.call_date >= :startDate and crd.call_date <= :endDate)) " +
            "and cr.type in (:appointmentTypes)";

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
     * Find a list of CallRegister by village IDs and user IDs.
     *
     * @param villageIds - List of village IDs
     * @return List of CallRegister entities
     */
    @Query(value = GET_CALL_REGISTER_BY_VILLAGE_ID, nativeQuery = true)
    List<Map<String, Object>> findByVillageIds(@Param(Constants.VILLAGE_IDS) Set<String> villageIds, @Param(Constants.START_DATE) Date startDate,
                                               @Param(Constants.END_DATE) Date endDate, @Param(Constants.APPOINTMENT_TYPES) List<AppointmentType> appointmentTypes);

    /**
     * Find a list of CallRegister by village IDs and user IDs.
     *
     * @param villageIds - List of village IDs
     * @return List of CallRegister entities
     */
    @Query(value = GET_CALL_REGISTER_DETAILS_BY_VILLAGE_ID, nativeQuery = true)
    List<Map<String, Object>> findCallRegisterByVillageIdsWithDetails(@Param(Constants.VILLAGE_IDS) Set<String> villageIds, @Param(Constants.START_DATE) Date startDate,
                                               @Param(Constants.END_DATE) Date endDate, @Param(Constants.APPOINTMENT_TYPES) List<AppointmentType> appointmentTypes);


    /**
     * Find a List of CallRegister by Encounter types
     *
     * @param memberId      - Member Id
     * @param encounterType - List of Encounter type
     * @param type          - List of Appointment type
     * @param isCompleted   - Is completed
     * @return List<CallRegister>
     */
    List<CallRegister> findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(String memberId, List<String> encounterType,
                                                                                              List<AppointmentType> type, Boolean isCompleted);

    /**
     * Find a List of CallRegister by memberId
     *
     * @param memberId    - Member Id
     * @param isCompleted - Is completed
     * @return List<CallRegister>
     */
    List<CallRegister> findByMemberIdAndIsCompletedAndIsDeletedFalse(String memberId, Boolean isCompleted);

    /**
     * Find a  CallRegister by memberId and Type
     *
     * @param memberId - Member Id
     * @param type     - Is completed
     * @return CallRegister
     */
    CallRegister findByMemberIdAndTypeAndIsDeletedFalse(String memberId, AppointmentType type);
}
