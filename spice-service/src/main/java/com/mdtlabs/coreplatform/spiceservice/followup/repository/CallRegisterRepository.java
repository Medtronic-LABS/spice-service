package com.mdtlabs.coreplatform.spiceservice.followup.repository;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /**
     * Incremental sync window shared by the offline follow-up queries below.
     * <p>
     * An incremental response carries every follow-up that is currently due, plus anything written in
     * the sync window. Due-ness is decided by the clinical block in each query — encounter date plus
     * five complete days for REFERRED, next visit date minus two days for HH_VISIT — so this fragment
     * only has to let open rows through. Filtering on {@code updatedAt} alone cannot work here: a
     * follow-up becomes due because time passed, which never touches the row, so an
     * {@code updatedAt > lastSyncTime} gate hides it from every incremental sync for good.
     * <p>
     * The {@code updatedAt} arm remains so that state changes on rows that are <em>not</em> currently
     * due — call attempts, completion — still reach the device.
     */
    String INCREMENTAL_SYNC_WINDOW =
            " and (cast(:lastSyncTime as Date) is null" +
            " OR (callRegister.updatedAt > :lastSyncTime" +
            " and (cast(:currentSyncTime as Date) is null OR callRegister.updatedAt <= :currentSyncTime))" +
            " OR (callRegister.isCompleted is null or callRegister.isCompleted = false))";

    // Optional sync/filter params: compare columns directly (no CAST on column) so btree indexes apply.
    // Null-parameter checks use CAST(:param AS type) only on the bind value — that does not defeat indexes.
    String GET_CALL_REGISTER_BY_VILLAGE_IDS = "FROM CallRegister as callRegister where" +
            " (COALESCE(:villageIds) is null OR (callRegister.villageId in (:villageIds)))" +
            " and ((callRegister.type = 'HH_VISIT' and callRegister.nextVisitDate < :householdVisitDate)" +
            " or (callRegister.type = 'REFERRED' and callRegister.encounterDate <= :referralDate)" +
            " or (callRegister.type = 'MEDICAL_REVIEW' and callRegister.nextVisitDate < :medicalReviewDate))" +
            INCREMENTAL_SYNC_WINDOW +
            " and (cast(:isCompleted as Boolean) is null OR (callRegister.isCompleted = :isCompleted))" +
            " and callRegister.isDeleted=false";

    String GET_CALL_REGISTER_BY_CREATED_BY = "FROM CallRegister as callRegister where" +
            " callRegister.createdBy = :createdBy" +
            " and ((callRegister.type = 'HH_VISIT' and callRegister.nextVisitDate < :householdVisitDate)" +
            " or (callRegister.type = 'REFERRED' and callRegister.encounterDate <= :referralDate)" +
            " or (callRegister.type = 'MEDICAL_REVIEW' and callRegister.nextVisitDate < :medicalReviewDate))" +
            INCREMENTAL_SYNC_WINDOW +
            " and (cast(:isCompleted as Boolean) is null OR (callRegister.isCompleted = :isCompleted))" +
            " and callRegister.isDeleted=false";

    // V2 variants: identical query today, kept as separate constants so the offline-sync
    // /follow-ups-v2 path (findByVillageIdsV2/findByCreatedByV2 below) can evolve independently
    // (e.g. indexing/incremental-window changes) without touching GET_CALL_REGISTER_BY_VILLAGE_IDS /
    // GET_CALL_REGISTER_BY_CREATED_BY, which still back /fetch-synced-data and /follow-up/list.
    String GET_CALL_REGISTER_BY_VILLAGE_IDS_V2 = "FROM CallRegister as callRegister where" +
            " (COALESCE(:villageIds) is null OR (callRegister.villageId in (:villageIds)))" +
            " and ((callRegister.type = 'HH_VISIT' and callRegister.nextVisitDate < :householdVisitDate)" +
            " or (callRegister.type = 'REFERRED' and callRegister.encounterDate <= :referralDate)" +
            " or (callRegister.type = 'MEDICAL_REVIEW' and callRegister.nextVisitDate < :medicalReviewDate))" +
            INCREMENTAL_SYNC_WINDOW +
            " and (cast(:isCompleted as Boolean) is null OR (callRegister.isCompleted = :isCompleted))" +
            " and callRegister.isDeleted=false";

    String GET_CALL_REGISTER_BY_CREATED_BY_V2 = "FROM CallRegister as callRegister where" +
            " callRegister.createdBy = :createdBy" +
            " and ((callRegister.type = 'HH_VISIT' and callRegister.nextVisitDate < :householdVisitDate)" +
            " or (callRegister.type = 'REFERRED' and callRegister.encounterDate <= :referralDate)" +
            " or (callRegister.type = 'MEDICAL_REVIEW' and callRegister.nextVisitDate < :medicalReviewDate))" +
            INCREMENTAL_SYNC_WINDOW +
            " and (cast(:isCompleted as Boolean) is null OR (callRegister.isCompleted = :isCompleted))" +
            " and callRegister.isDeleted=false";

    // Join casts the VARCHAR village_id side so idx_user_village_village (bigint) remains usable.
    // REFERRED window rewritten as a range on encounter_date so idx_call_register_encounter_date can apply.
    // uv.is_active/is_deleted are filtered in the join itself, not just the SK's own record - once
    // a village is reassigned, user_village keeps the closed historical row (UHIS-2538 effective
    // dating), and without this filter a village with any reassignment history would fan out this
    // call register to both the old and the new SK instead of just the current one.
    String GET_CALL_REGISTER_BY_VILLAGE_ID = "select cr.patient_id as patientId, cr.patient_status as patientStatus, " +
            "cr.is_completed as completed, cr.created_by as createdBy, cr.updated_by as updatedBy, cr.attempts as attempts ,cr" +
            ".encounter_type as encounterType, cr.visits as visits, cr.type as type , uv.user_id as " +
            "chwId, uv.village_id as villageId from " +
            "call_register cr join user_village uv on uv.village_id = CAST(NULLIF(cr.village_id, '') AS bigint) " +
            "AND uv.is_active = true AND uv.is_deleted = false AND cr.is_completed = false where" +
            " (COALESCE(:villageIds) is null OR (cr.village_id in (:villageIds))) " +
            "and (cast(:startDate as Date) is null OR ((cr.type = 'HH_VISIT' and cr.next_visit_date >= :startDate " +
            "and cr.next_visit_date <= :endDate) or (cr.type = 'REFERRED' and cr.encounter_date >= (:startDate - INTERVAL '2 days') " +
            "and cr.encounter_date <= (:endDate - INTERVAL '2 days')) or (cr.type = 'MEDICAL_REVIEW' and " +
            "cr.next_visit_date >= :startDate " + "and cr.next_visit_date <= :endDate))) " +
            "and cr.type in (:appointmentTypes)";

    String GET_CALL_REGISTER_DETAILS_BY_VILLAGE_ID = "select cr.patient_id as patientId, cr.patient_status as " +
            "patientStatus, cr.is_completed as completed, cr.created_by as createdBy, cr.updated_by as updatedBy, " +
            "cr.attempts as attempts ,cr.encounter_type as encounterType, cr.visits as visits, cr.type as type , uv.user_id as " +
            "chwId, uv.village_id as villageId from " +
            "call_register cr join user_village uv on uv.village_id = CAST(NULLIF(cr.village_id, '') AS bigint) " +
            "AND uv.is_active = true AND uv.is_deleted = false " +
            "join call_register_detail crd on crd.call_register_id = cr.id where" +
            " (COALESCE(:villageIds) is null OR (cr.village_id in (:villageIds)))" +
            " and (cast(:startDate as Date) is null OR " +
            "(crd.call_date >= :startDate and crd.call_date <= :endDate)) " +
            "and cr.type in (:appointmentTypes)";

    // Date columns are timestamptz — compare directly. CAST only bind params for null checks.
    // Village join casts the VARCHAR side so village_pkey remains a plain equality lookup.
    String GET_CALL_REGISTERS_BY_PATIENT_IDS = " SELECT CR.*, VILLAGE.ID AS VILLAGE_ID, VILLAGE.NAME AS VILLAGE_NAME, " +
            " HF.ID AS HEALTH_FACILITY_ID, HF.NAME AS HEALTH_FACILITY_NAME, CF.ID AS CHIEFDOM_ID, " +
            " CF.NAME AS CHIEFDOM_NAME, DT.ID AS DISTRICT_ID, DT.NAME AS DISTRICT_NAME, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE IS NULL THEN CR.NEXT_BP_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE IS NULL THEN CR.NEXT_BG_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE < CR.NEXT_BG_ASSESSMENT_DATE AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE CR.NEXT_BG_ASSESSMENT_DATE END AS ASSESSMENT_DATE, " +
            " CASE WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END AS MEDICAL_REVIEW_DATE, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END AS NEXT_BG_ASSESSMENT_DATE, " +
            " CASE WHEN CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END AS NEXT_BP_ASSESSMENT_DATE , " +
            " GREATEST(CASE " +
            " WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END, CASE WHEN " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , CASE " +
            " WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) " +
            " AS DUE_DATE " +
            " FROM CALL_REGISTER CR " +
            " LEFT JOIN VILLAGE ON VILLAGE.ID = CAST(NULLIF(CR.VILLAGE_ID, '') AS INTEGER) " +
            " LEFT JOIN HEALTH_FACILITY HF ON HF.FHIR_ID = CR.REFERRED_SITE_ID " +
            " LEFT JOIN CHIEFDOM CF ON CF.ID = HF.CHIEFDOM_ID " +
            " LEFT JOIN DISTRICT DT ON DT.ID = HF.DISTRICT_ID " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (COALESCE(:patientIds) IS NULL OR CR.PATIENT_ID IN (:patientIds)) ";

    String GET_PATIENT_IDS_BY_SCREENING_DATE_TIME = "SELECT CR.PATIENT_ID FROM CALL_REGISTER CR " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = true " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND (CAST(:startDate AS TIMESTAMP) IS NULL OR CR.SCREENING_DATE_TIME >= CAST(:startDate AS TIMESTAMP)) " +
            " AND (CAST(:endDate AS TIMESTAMP) IS NULL OR CR.SCREENING_DATE_TIME <= CAST(:endDate AS TIMESTAMP)) ";

    String GET_PATIENTS_BY_SCREENING_DATE_TIME = "SELECT CR.*, VILLAGE.ID AS VILLAGE_ID, VILLAGE.NAME AS VILLAGE_NAME, " +
            " HF.ID AS HEALTH_FACILITY_ID, HF.NAME AS HEALTH_FACILITY_NAME, CF.ID AS CHIEFDOM_ID, " +
            " CF.NAME AS CHIEFDOM_NAME, DT.ID AS DISTRICT_ID, DT.NAME AS DISTRICT_NAME FROM CALL_REGISTER CR " +
            " LEFT JOIN VILLAGE ON VILLAGE.ID = CAST(NULLIF(CR.VILLAGE_ID, '') AS INTEGER) " +
            " LEFT JOIN HEALTH_FACILITY HF ON HF.FHIR_ID = CR.REFERRED_SITE_ID " +
            " LEFT JOIN CHIEFDOM CF ON CF.ID = HF.CHIEFDOM_ID " +
            " LEFT JOIN DISTRICT DT ON DT.ID = HF.DISTRICT_ID " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = true " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND (CAST(:startDate AS TIMESTAMP) IS NULL OR CR.SCREENING_DATE_TIME >= CAST(:startDate AS TIMESTAMP)) " +
            " AND (CAST(:endDate AS TIMESTAMP) IS NULL OR CR.SCREENING_DATE_TIME <= CAST(:endDate AS TIMESTAMP)) ";

    String GET_PATIENT_IDS_BY_ASSESSMENT_DATE_TIME = " SELECT CR.PATIENT_ID FROM CALL_REGISTER CR " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = TRUE " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND ((CR.NEXT_BG_ASSESSMENT_DATE IS NOT NULL AND CR.NEXT_BG_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day')) " +
            " OR (CR.NEXT_BP_ASSESSMENT_DATE IS NOT NULL AND CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day'))) " +
            " AND (CAST(:startDate AS TIMESTAMP) IS NULL AND CAST(:endDate AS TIMESTAMP) IS NULL " +
            " OR CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE IS NULL " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) " +
            " AND CR.NEXT_BP_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE IS NULL " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) AND CR.NEXT_BG_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE > CR.NEXT_BG_ASSESSMENT_DATE AND CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) AND CR.NEXT_BP_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) " +
            " ELSE CR.NEXT_BG_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) AND CR.NEXT_BG_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) END ) ";

    String GET_ASSESSMENT_CALL_REGISTERS = " SELECT CR.*, VILLAGE.ID AS VILLAGE_ID, VILLAGE.NAME AS VILLAGE_NAME, " +
            " HF.ID AS HEALTH_FACILITY_ID, HF.NAME AS HEALTH_FACILITY_NAME, CF.ID AS CHIEFDOM_ID, " +
            " CF.NAME AS CHIEFDOM_NAME, DT.ID AS DISTRICT_ID, DT.NAME AS DISTRICT_NAME, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE IS NULL THEN CR.NEXT_BP_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE IS NULL THEN CR.NEXT_BG_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE < CR.NEXT_BG_ASSESSMENT_DATE AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE CR.NEXT_BG_ASSESSMENT_DATE END AS assessment_date " +
            " FROM CALL_REGISTER CR " +
            " LEFT JOIN VILLAGE ON VILLAGE.ID = CAST(NULLIF(CR.VILLAGE_ID, '') AS INTEGER) " +
            " LEFT JOIN HEALTH_FACILITY HF ON HF.FHIR_ID = CR.REFERRED_SITE_ID " +
            " LEFT JOIN CHIEFDOM CF ON CF.ID = HF.CHIEFDOM_ID " +
            " LEFT JOIN DISTRICT DT ON DT.ID = HF.DISTRICT_ID " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = TRUE " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND ((CR.NEXT_BG_ASSESSMENT_DATE IS NOT NULL AND CR.NEXT_BG_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day')) " +
            " OR (CR.NEXT_BP_ASSESSMENT_DATE IS NOT NULL AND CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day'))) " +
            " AND (CAST(:startDate AS TIMESTAMP) IS NULL AND CAST(:endDate AS TIMESTAMP) IS NULL " +
            " OR CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE IS NULL " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) " +
            " AND CR.NEXT_BP_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE IS NULL " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) AND CR.NEXT_BG_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE > CR.NEXT_BG_ASSESSMENT_DATE AND CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) AND CR.NEXT_BP_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) " +
            " ELSE CR.NEXT_BG_ASSESSMENT_DATE >= CAST(:startDate AS TIMESTAMP) AND CR.NEXT_BG_ASSESSMENT_DATE <= CAST(:endDate AS TIMESTAMP) END ) ";

    String GET_LOST_TO_FOLLOWUP_PATIENT_IDS = " SELECT CR.PATIENT_ID FROM CALL_REGISTER CR " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = TRUE " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND ((CR.NEXT_BP_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day') OR " +
            " (CR.NEXT_BG_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BG_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " OR (CR.NEXT_MEDICAL_REVIEW_DATE IS NOT NULL AND " +
            " CR.NEXT_MEDICAL_REVIEW_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day')) " +
            " AND ( cr.is_completed = false or (CR.UPDATED_AT < CR.NEXT_MEDICAL_REVIEW_DATE " +
            " AND (CR.NEXT_MEDICAL_REVIEW_DATE IS NOT NULL AND " +
            " CR.NEXT_MEDICAL_REVIEW_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day')) " +
            " OR (CR.UPDATED_AT < CR.NEXT_BP_ASSESSMENT_DATE " +
            " AND (CR.NEXT_BP_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day'))" +
            " OR (CR.UPDATED_AT < CR.NEXT_BG_ASSESSMENT_DATE AND (CR.NEXT_BG_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BG_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day'))) " +
            " AND ((CAST(:startDate AS TIMESTAMP) IS NULL AND CAST(:endDate AS TIMESTAMP) IS NULL) OR (GREATEST(CASE " +
            " WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END, CASE WHEN " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , CASE " +
            " WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) >= (CAST(:startDate AS TIMESTAMP) " +
            " - INTERVAL '90 day') AND GREATEST(CASE WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= " +
            " (CURRENT_TIMESTAMP - INTERVAL '90 day') THEN CR.NEXT_MEDICAL_REVIEW_DATE " +
            " ELSE NULL END , " +
            " CASE WHEN CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) " +
            " <= (CAST(:endDate AS TIMESTAMP) - INTERVAL '90 day'))) ";

    String GET_LOST_TO_FOLLOWUP_CALL_REGISTERS = " SELECT CR.id as callRegisterId, CR.*, " +
            " CASE WHEN CR.IS_COMPLETED = FALSE THEN CR.ID ELSE NULL END AS ID, " +
            " CASE WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END AS MEDICAL_REVIEW_DATE, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END AS NEXT_BG_ASSESSMENT_DATE, " +
            " CASE WHEN CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END AS NEXT_BP_ASSESSMENT_DATE , " +
            " GREATEST(CASE " +
            " WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END, CASE WHEN " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , CASE " +
            " WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) " +
            " AS DUE_DATE , " +
            " VILLAGE.ID AS VILLAGE_ID, VILLAGE.NAME AS VILLAGE_NAME, " +
            " HF.ID AS HEALTH_FACILITY_ID, HF.NAME AS HEALTH_FACILITY_NAME, CF.ID AS CHIEFDOM_ID, " +
            " CF.NAME AS CHIEFDOM_NAME, DT.ID AS DISTRICT_ID, DT.NAME AS DISTRICT_NAME, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE IS NULL THEN CR.NEXT_BP_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE IS NULL THEN CR.NEXT_BG_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE > CR.NEXT_BG_ASSESSMENT_DATE AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE < (CURRENT_DATE + INTERVAL '1 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE CR.NEXT_BG_ASSESSMENT_DATE END AS ASSESSMENT_DATE " +
            " FROM CALL_REGISTER CR " +
            " LEFT JOIN VILLAGE ON VILLAGE.ID = CAST(NULLIF(CR.VILLAGE_ID, '') AS INTEGER) " +
            " LEFT JOIN HEALTH_FACILITY HF ON HF.FHIR_ID = CR.REFERRED_SITE_ID " +
            " LEFT JOIN CHIEFDOM CF ON CF.ID = HF.CHIEFDOM_ID " +
            " LEFT JOIN DISTRICT DT ON DT.ID = HF.DISTRICT_ID " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = TRUE " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND ((CR.NEXT_BP_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day') OR " +
            " (CR.NEXT_BG_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BG_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " OR (CR.NEXT_MEDICAL_REVIEW_DATE IS NOT NULL AND " +
            " CR.NEXT_MEDICAL_REVIEW_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day')) " +
            " AND ( cr.is_completed = false or  (CR.UPDATED_AT < CR.NEXT_MEDICAL_REVIEW_DATE " +
            " AND (CR.NEXT_MEDICAL_REVIEW_DATE IS NOT NULL AND " +
            " CR.NEXT_MEDICAL_REVIEW_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day')) " +
            " OR (CR.UPDATED_AT < CR.NEXT_BP_ASSESSMENT_DATE " +
            " AND (CR.NEXT_BP_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day'))" +
            " OR (CR.UPDATED_AT < CR.NEXT_BG_ASSESSMENT_DATE AND (CR.NEXT_BG_ASSESSMENT_DATE IS NOT NULL AND " +
            " CR.NEXT_BG_ASSESSMENT_DATE <= CURRENT_TIMESTAMP - INTERVAL '90 day'))) " +
            " AND ((CAST(:startDate AS TIMESTAMP) IS NULL AND CAST(:endDate AS TIMESTAMP) IS NULL) OR (GREATEST(CASE " +
            " WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END, CASE WHEN " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , CASE " +
            " WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) >= (CAST(:startDate AS TIMESTAMP) " +
            " - INTERVAL '90 day') AND GREATEST(CASE WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= " +
            " (CURRENT_TIMESTAMP - INTERVAL '90 day') THEN CR.NEXT_MEDICAL_REVIEW_DATE " +
            " ELSE NULL END , " +
            " CASE WHEN CR.NEXT_BP_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CURRENT_TIMESTAMP - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) " +
            " <= (CAST(:endDate AS TIMESTAMP) - INTERVAL '90 day'))) ";

    String GET_MEDICAL_REVIEW_FOLLOWUP_PATIENT_IDS = "SELECT CR.PATIENT_ID FROM CALL_REGISTER CR " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = true " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND (CAST(:startDate AS TIMESTAMP) IS NULL OR CR.NEXT_MEDICAL_REVIEW_DATE >= CAST(:startDate AS TIMESTAMP)) " +
            " AND (CAST(:endDate AS TIMESTAMP) IS NULL OR CR.NEXT_MEDICAL_REVIEW_DATE <= CAST(:endDate AS TIMESTAMP)) " +
            " AND (CR.NEXT_MEDICAL_REVIEW_DATE IS NOT NULL AND " +
            " CR.NEXT_MEDICAL_REVIEW_DATE < (CURRENT_DATE + INTERVAL '1 day')) ";

    String GET_MEDICAL_REVIEW_FOLLOWUP_LIST = "SELECT CR.*, VILLAGE.ID AS VILLAGE_ID, VILLAGE.NAME AS VILLAGE_NAME, " +
            " HF.ID AS HEALTH_FACILITY_ID, HF.NAME AS HEALTH_FACILITY_NAME, CF.ID AS CHIEFDOM_ID, " +
            " CF.NAME AS CHIEFDOM_NAME, DT.ID AS DISTRICT_ID, DT.NAME AS DISTRICT_NAME FROM CALL_REGISTER CR " +
            " LEFT JOIN VILLAGE ON VILLAGE.ID = CAST(NULLIF(CR.VILLAGE_ID, '') AS INTEGER) " +
            " LEFT JOIN HEALTH_FACILITY HF ON HF.FHIR_ID = CR.REFERRED_SITE_ID " +
            " LEFT JOIN CHIEFDOM CF ON CF.ID = HF.CHIEFDOM_ID " +
            " LEFT JOIN DISTRICT DT ON DT.ID = HF.DISTRICT_ID " +
            " WHERE (COALESCE(:referredSiteId) is null OR CR.REFERRED_SITE_ID = :referredSiteId) " +
            " AND CR.\"type\" = :type AND CR.IS_COMPLETED = :isCompleted AND CR.IS_DELETED = FALSE " +
            " AND (((:retryAttempts) IS NULL OR (CASE WHEN CR.IS_COMPLETED = true " +
            " THEN 0 ELSE CR.ATTEMPTS END) IN (:retryAttempts)) OR ((:callRegisterCount) = 0 " +
            " AND CR.ATTEMPTS IS NULL)) " +
            " AND (CAST(:startDate AS TIMESTAMP) IS NULL OR CR.NEXT_MEDICAL_REVIEW_DATE >= CAST(:startDate AS TIMESTAMP)) " +
            " AND (CAST(:endDate AS TIMESTAMP) IS NULL OR CR.NEXT_MEDICAL_REVIEW_DATE <= CAST(:endDate AS TIMESTAMP)) " +
            " AND (CR.NEXT_MEDICAL_REVIEW_DATE IS NOT NULL AND " +
            " CR.NEXT_MEDICAL_REVIEW_DATE < (CURRENT_DATE + INTERVAL '1 day')) ";

    String FETCH_ALL_CALL_REGISTERS = "SELECT CR.*, VILLAGE.ID AS VILLAGE_ID, VILLAGE.NAME AS VILLAGE_NAME, " +
            " HF.ID AS HEALTH_FACILITY_ID, HF.NAME AS HEALTH_FACILITY_NAME, CF.ID AS CHIEFDOM_ID, " +
            " CF.NAME AS CHIEFDOM_NAME, DT.ID AS DISTRICT_ID, DT.NAME AS DISTRICT_NAME, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE IS NULL " +
            " AND CR.NEXT_BP_ASSESSMENT_DATE <= CAST(:currentSyncTime AS TIMESTAMP)  THEN CR.NEXT_BP_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE IS NULL " +
            " AND CR.NEXT_BG_ASSESSMENT_DATE <= CAST(:currentSyncTime AS TIMESTAMP) THEN CR.NEXT_BG_ASSESSMENT_DATE " +
            " WHEN CR.NEXT_BP_ASSESSMENT_DATE < CR.NEXT_BG_ASSESSMENT_DATE AND " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= CAST(:currentSyncTime AS TIMESTAMP) " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE CR.NEXT_BG_ASSESSMENT_DATE END AS ASSESSMENT_DATE, " +
            " CASE WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CAST(:currentSyncTime AS TIMESTAMP) - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END AS MEDICAL_REVIEW_DATE, " +
            " CASE WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CAST(:currentSyncTime AS TIMESTAMP) - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END AS NEXT_BG_ASSESSMENT_DATE, " +
            " CASE WHEN CR.NEXT_BP_ASSESSMENT_DATE <= (CAST(:currentSyncTime AS TIMESTAMP) - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END AS NEXT_BP_ASSESSMENT_DATE , " +
            " GREATEST(CASE " +
            " WHEN CR.NEXT_MEDICAL_REVIEW_DATE <= (CAST(:currentSyncTime AS TIMESTAMP) - INTERVAL '90 day') " +
            " THEN CR.NEXT_MEDICAL_REVIEW_DATE ELSE NULL END, CASE WHEN " +
            " CR.NEXT_BP_ASSESSMENT_DATE <= (CAST(:currentSyncTime AS TIMESTAMP) - INTERVAL '90 day') " +
            " THEN CR.NEXT_BP_ASSESSMENT_DATE ELSE NULL END , CASE " +
            " WHEN CR.NEXT_BG_ASSESSMENT_DATE <= (CAST(:currentSyncTime AS TIMESTAMP) - INTERVAL '90 day') " +
            " THEN CR.NEXT_BG_ASSESSMENT_DATE ELSE NULL END) " +
            " AS DUE_DATE " +
            " FROM CALL_REGISTER CR " +
            " LEFT JOIN VILLAGE ON VILLAGE.ID = CAST(NULLIF(CR.VILLAGE_ID, '') AS INTEGER) " +
            " LEFT JOIN HEALTH_FACILITY HF ON HF.FHIR_ID = CR.REFERRED_SITE_ID " +
            " LEFT JOIN CHIEFDOM CF ON CF.ID = HF.CHIEFDOM_ID " +
            " LEFT JOIN DISTRICT DT ON DT.ID = HF.DISTRICT_ID " +
            " WHERE CR.\"type\" = :type " +
            " AND CR.UPDATED_AT <= :currentSyncTime " +
            " AND (CAST(:lastSyncTime AS TIMESTAMP) IS NULL OR CR.UPDATED_AT > CAST(:lastSyncTime AS TIMESTAMP)) " +
            " AND (COALESCE(:villageIds) IS NULL OR CR.VILLAGE_ID IN (:villageIds)) ";

    /**
     * Find a CallRegister by id
     *
     * @param id - Id
     * @return CallRegister
     */
    CallRegister findByIdAndIsDeletedFalse(Long id);

    /**
     * Find a CallRegister by id
     *
     * @param id - Id
     * @return CallRegister
     */
    CallRegister findByIdAndIsDeletedFalseAndIsCompletedFalse(Long id);

    /**
     * Find a List of CallRegister by Village ids and cut off date
     *
     * @param villageIds         - Village Ids
     * @param householdVisitDate - Household Visit Date
     * @param referralDate       - Referral Date
     * @param medicalReviewDate  - Medical Review Date
     * @param lastSyncTime       - optional incremental sync lower bound
     * @param currentSyncTime    - optional incremental sync upper bound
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
     * Find call registers created by a specific user (e.g. CHCP offline sync),
     * using the same date windows and sync filters as village-scoped offline follow-ups.
     *
     * @param createdBy          spice user id that created the call register
     * @param householdVisitDate HH_VISIT cutoff (nextVisitDate must be before this)
     * @param referralDate       REFERRED cutoff (encounterDate on or before this day-6 threshold)
     * @param medicalReviewDate  MEDICAL_REVIEW cutoff
     * @param lastSyncTime       optional incremental sync lower bound
     * @param currentSyncTime    optional incremental sync upper bound
     * @param isCompleted        optional completed filter; null skips the filter
     * @return matching call registers
     */
    @Query(value = GET_CALL_REGISTER_BY_CREATED_BY)
    List<CallRegister> findByCreatedBy(@Param(Constants.CREATED_BY) Long createdBy,
                                       @Param(Constants.HOUSEHOLD_VISIT_DATE) Date householdVisitDate,
                                       @Param(Constants.REFERRAL_DATE) Date referralDate,
                                       @Param(Constants.MEDICAL_REVIEW_DATE) Date medicalReviewDate,
                                       @Param(Constants.LAST_SYNC_TIME) Date lastSyncTime,
                                       @Param(Constants.CURRENT_SYNC_TIME) Date currentSyncTime,
                                       @Param(Constants.IS_COMPLETED) Boolean isCompleted);

    /**
     * V2 variant of {@link #findByVillageIds}, used only by
     * {@code FollowUpServiceImpl.getFollowUpListV2} (the {@code /offline-sync/follow-ups}
     * path). {@link #findByVillageIds} is unaffected and still backs {@code /fetch-synced-data}.
     */
    @Query(value = GET_CALL_REGISTER_BY_VILLAGE_IDS_V2)
    List<CallRegister> findByVillageIdsV2(@Param(Constants.VILLAGE_IDS) List<String> villageIds,
                                        @Param(Constants.HOUSEHOLD_VISIT_DATE) Date householdVisitDate,
                                        @Param(Constants.REFERRAL_DATE) Date referralDate,
                                        @Param(Constants.MEDICAL_REVIEW_DATE) Date medicalReviewDate,
                                        @Param(Constants.LAST_SYNC_TIME) Date lastSyncTime,
                                        @Param(Constants.CURRENT_SYNC_TIME) Date currentSyncTime,
                                        @Param(Constants.IS_COMPLETED) Boolean isCompleted);

    /**
     * V2 variant of {@link #findByCreatedBy}, used only by
     * {@code FollowUpServiceImpl.getFollowUpListV2} (the {@code /offline-sync/follow-ups}
     * path). {@link #findByCreatedBy} is unaffected and still backs {@code /fetch-synced-data}.
     */
    @Query(value = GET_CALL_REGISTER_BY_CREATED_BY_V2)
    List<CallRegister> findByCreatedByV2(@Param(Constants.CREATED_BY) Long createdBy,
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
                                               @Param(Constants.END_DATE) Date endDate, @Param(Constants.APPOINTMENT_TYPES) List<String> appointmentTypes);

    /**
     * Find a list of CallRegister by village IDs and user IDs.
     *
     * @param villageIds - List of village IDs
     * @return List of CallRegister entities
     */
    @Query(value = GET_CALL_REGISTER_DETAILS_BY_VILLAGE_ID, nativeQuery = true)
    List<Map<String, Object>> findCallRegisterByVillageIdsWithDetails(@Param(Constants.VILLAGE_IDS) Set<String> villageIds, @Param(Constants.START_DATE) Date startDate,
                                               @Param(Constants.END_DATE) Date endDate, @Param(Constants.APPOINTMENT_TYPES) List<String> appointmentTypes);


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

    /**
     * Fetch list of call register based on member id and is completed and type.
     *
     * @param memberId member id for call register
     * @param type call type
     * @return list of call register
     */
    List<CallRegister> findByMemberIdAndTypeAndIsDeletedFalseAndIsCompletedFalse(String memberId, AppointmentType type);

    /**
     * Fetch open call registers for a member matching any of the given appointment types.
     */
    List<CallRegister> findByMemberIdAndTypeInAndIsDeletedFalseAndIsCompletedFalse(String memberId,
            Collection<AppointmentType> types);

    /**
     * Fetch list of call registers based on member ids and type.
     *
     * @param memberIds member ids for call register
     * @param type call type
     * @return list of call register
     */
    List<CallRegister> findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedFalse(List<String> memberIds,
            AppointmentType type);

    /**
     * Fetch completed call registers for the given member ids and appointment type.
     *
     * @param memberIds member ids for call register
     * @param type call type
     * @return list of completed call registers
     */
    List<CallRegister> findByMemberIdInAndTypeAndIsDeletedFalseAndIsCompletedTrue(List<String> memberIds,
            AppointmentType type);

    /**
     * Fetch the call register details from the call register.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param patientIds set of patient ids
     * @return the call register details as a page object.
     */
    @Query(value = GET_CALL_REGISTERS_BY_PATIENT_IDS, nativeQuery = true)
    List<Map<String, Object>> getCallRegisterByPatientIds(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                          @Param(Constants.TYPE) String type,
                                                          @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                          @Param(Constants.PATIENT_IDS) Set<String> patientIds);

    /**
     * Fetch the call register details from the call register. It includes the chiefdom, district, health facility,
     * village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @return the call register details as a page object.
     */
    @Query(value = GET_PATIENT_IDS_BY_SCREENING_DATE_TIME, nativeQuery = true)
    List<Map<String, Object>> getScreeningCallRegisterPatientIds(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                                 @Param(Constants.TYPE) String type,
                                                                 @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                                 @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                                 @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                                 @Param(Constants.START_DATE) String startDate,
                                                                 @Param(Constants.END_DATE) String endDate);

    /**
     * Fetch the call register details from the call register. It includes the chiefdom, district, health facility,
     * village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param pageable pageable information contains the no of call register details to fetch and sort details
     * @return the call register details as a page object.
     */
    @Query(value = GET_PATIENTS_BY_SCREENING_DATE_TIME, nativeQuery = true)
    Page<Map<String, Object>> getScreeningCallRegister(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                       @Param(Constants.TYPE) String type,
                                                       @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                       @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                       @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                       @Param(Constants.START_DATE) String startDate,
                                                       @Param(Constants.END_DATE) String endDate,
                                                       Pageable pageable);

    /**
     * Fetch the assessment call register details from the call register. It includes the chiefdom, district,
     * health facility, village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param retryAttempts retry attempts to fetch the call register details
     * @param callRegisterCount call register count to map with call register count
     * @param startDate start date to fetch the call register details
     * @param endDate end date
     * @return the call register details as a page object.
     */
    @Query(value = GET_PATIENT_IDS_BY_ASSESSMENT_DATE_TIME, nativeQuery = true)
    List<Map<String, Object>> getAssessmentCallRegisterPatientIds(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                        @Param(Constants.TYPE) String type,
                                                        @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                        @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                        @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                        @Param(Constants.START_DATE) String startDate,
                                                        @Param(Constants.END_DATE) String endDate);

    /**
     * Fetch the assessment call register details from the call register. It includes the chiefdom, district,
     * health facility, village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param retryAttempts retry attempts to fetch the call register details
     * @param callRegisterCount call register count to map with call register count
     * @param startDate start date to fetch the call register details
     * @param endDate end date
     * @param pageable pageable information contains the no of call register details to fetch and sort details
     * @return the call register details as a page object.
     */
    @Query(value = GET_ASSESSMENT_CALL_REGISTERS, nativeQuery = true)
    Page<Map<String, Object>> getAssessmentCallRegister(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                        @Param(Constants.TYPE) String type,
                                                        @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                        @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                        @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                        @Param(Constants.START_DATE) String startDate,
                                                        @Param(Constants.END_DATE) String endDate,
                                                        Pageable pageable);

    /**
     * Fetch the lost to follow up call register details from the call register. It includes the chiefdom, district,
     * health facility, village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param retryAttempts retry attempts to fetch the call register details
     * @param callRegisterCount call register count to map with call register count
     * @param startDate start date to fetch the call register details
     * @param endDate end date
     * @return the call register details as a page object.
     */
    @Query(value = GET_LOST_TO_FOLLOWUP_PATIENT_IDS, nativeQuery = true)
    List<Map<String, Object>> getLostToFollowUpCallRegisterPatientIds(@Param(Constants.TYPE) String type,
                                                            @Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                            @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                            @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                            @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                            @Param(Constants.START_DATE) String startDate,
                                                            @Param(Constants.END_DATE) String endDate);

    /**
     * Fetch the lost to follow up call register details from the call register. It includes the chiefdom, district,
     * health facility, village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param retryAttempts retry attempts to fetch the call register details
     * @param callRegisterCount call register count to map with call register count
     * @param startDate start date to fetch the call register details
     * @param endDate end date
     * @param pageable pageable information contains the no of call register details to fetch and sort details
     * @return the call register details as a page object.
     */
    @Query(value = GET_LOST_TO_FOLLOWUP_CALL_REGISTERS, nativeQuery = true)
    Page<Map<String, Object>> getLostToFollowUpCallRegister(@Param(Constants.TYPE) String type,
                                                            @Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                            @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                            @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                            @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                            @Param(Constants.START_DATE) String startDate,
                                                            @Param(Constants.END_DATE) String endDate,
                                                            Pageable pageable);


    /**
     * Fetch the assessment call register details from the call register. It includes the chiefdom, district,
     * health facility, village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param retryAttempts retry attempts to fetch the call register details
     * @param callRegisterCount call register count to map with call register count
     * @param startDate start date to fetch the call register details
     * @param endDate end date
     * @return the call register details as a page object.
     */
    @Query(value = GET_MEDICAL_REVIEW_FOLLOWUP_PATIENT_IDS, nativeQuery = true)
    List<Map<String, Object>> getMedicalReviewFollowUpCallRegisterPatientIds(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                                   @Param(Constants.TYPE) String type,
                                                                   @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                                   @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                                   @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                                   @Param(Constants.START_DATE) String startDate,
                                                                   @Param(Constants.END_DATE) String endDate);

    /**
     * Fetch the assessment call register details from the call register. It includes the chiefdom, district,
     * health facility, village details.
     *
     * @param referredSiteId referred site id to fetch the call register details
     * @param type AppointmentType to fetch the call register details
     * @param isCompleted whether the call register is completed or not
     * @param retryAttempts retry attempts to fetch the call register details
     * @param callRegisterCount call register count to map with call register count
     * @param startDate start date to fetch the call register details
     * @param endDate end date
     * @param pageable pageable information contains the no of call register details to fetch and sort details
     * @return the call register details as a page object.
     */
    @Query(value = GET_MEDICAL_REVIEW_FOLLOWUP_LIST, nativeQuery = true)
    Page<Map<String, Object>> getMedicalReviewFollowUpCallRegister(@Param(Constants.REFERRED_SITE_ID) String referredSiteId,
                                                                   @Param(Constants.TYPE) String type,
                                                                   @Param(Constants.IS_COMPLETED) boolean isCompleted,
                                                                   @Param(Constants.RETRY_ATTEMPTS) List<Integer> retryAttempts,
                                                                   @Param(Constants.CALL_REGISTER_COUNT) int callRegisterCount,
                                                                   @Param(Constants.START_DATE) String startDate,
                                                                   @Param(Constants.END_DATE) String endDate,
                                                                   Pageable pageable);

    /**
     * Get all call registers by updated at and village id and type, etc
     *
     * @param type AppointmentType to fetch the call register details.
     * @param lastSyncTime last sync time.
     * @param villageIds list of village id.
     * @param pageable pageable information contains the no of call register details to fetch and sort details
     * @return the call register details as a page object.
     */
    @Query(value = FETCH_ALL_CALL_REGISTERS, nativeQuery = true)
    Page<Map<String, Object>> getAllCallRegisters(@Param(Constants.TYPE) String type,
                                                  @Param(Constants.LAST_SYNC_TIME) Date lastSyncTime,
                                                  @Param(Constants.CURRENT_SYNC_TIME) Date currentSyncTime,
                                                  @Param(Constants.VILLAGE_IDS) List<String> villageIds,
                                                  Pageable pageable);

    /**
     * <p>
     * Fetch the  call registers of given member id
     * </p>
     *
     * @param memberId The member id of the patient
     * @return the call registers of given member id is returned.
     */
    List<CallRegister> findByMemberIdAndIsDeletedFalse(String memberId);

    /**
     * <p>
     * This method used to retrieve list of call register entities based on the user id
     * </p>
     *
     * @param userId of the call register.
     * @return the list of call register entities
     */
    List<CallRegister> findByUserIdAndIsInitiatedTrueAndIsDeletedFalse(Long userId);

    /**
     * <p>
     * This method used to retrieve list of call register entities based on the patient id and site id
     * </p>
     *
     * @param patientId patient id to fetch call registers.
     * @return the list of call register entities
     */
    List<CallRegister> findByPatientIdAndReferredSiteIdAndIsDeletedFalseAndIsCompletedFalse(String patientReference,
                                                                                            String siteReference);

    /**
     * <p>
     * Fetch the  call registers of given member id and encounter type
     * </p>
     *
     * @param memberId The member id of the patient
     * @param encounterType encounter type of patient
     * @return the call registers of given member id is returned.
     */
    CallRegister findByMemberIdAndEncounterTypeAndIsDeletedFalse(String memberId, String encounterType);
    
    List<CallRegister> findByPatientIdAndIsDeletedFalse(String patientId);

    /**
     * Find call registers by village ids.
     *
     * @param villageIds village and sub-village ids from FHIR member data
     * @return matching call register rows
     */
    List<CallRegister> findByVillageIdInAndIsDeletedFalse(List<String> villageIds);

    /**
     * Find call registers by encounter ids and appointment type.
     *
     * @param encounterIds encounter ids from FHIR follow-up list
     * @param type         appointment type such as REFERRED
     * @return matching call register rows
     */
    List<CallRegister> findByEncounterIdInAndTypeAndIsDeletedFalse(List<String> encounterIds, AppointmentType type);

    /**
     * Find call registers by encounter ids and any of the given appointment types.
     */
    List<CallRegister> findByEncounterIdInAndTypeInAndIsDeletedFalse(List<String> encounterIds,
            Collection<AppointmentType> types);

    /**
     * Find call registers by member ids and any of the given appointment types.
     */
    List<CallRegister> findByMemberIdInAndTypeInAndIsDeletedFalse(List<String> memberIds,
            Collection<AppointmentType> types);

    /**
     * Find call register by household id and encounter type and type
     * 
     * @param houserHoldId
     * @param encounterType
     * @param type
     * @param isCompleted
     * @param isDeleted
     * @return List<CallRegister>
     */
    List<CallRegister> findByHouseholdIdAndEncounterTypeAndTypeAndIsCompletedAndIsDeleted(String houserHoldId, String encounterType, AppointmentType type,
                                boolean isCompleted, boolean isDeleted);

    /**
     * Latest register of a member for one encounter and any of the given types, including soft-deleted rows.
     */
    CallRegister findFirstByMemberIdAndEncounterIdAndTypeInOrderByIdDesc(String memberId, String encounterId,
            Collection<AppointmentType> types);

    /**
     * Latest register of a member for any of the given types, including soft-deleted rows.
     */
    CallRegister findFirstByMemberIdAndTypeInOrderByIdDesc(String memberId, Collection<AppointmentType> types);
}
