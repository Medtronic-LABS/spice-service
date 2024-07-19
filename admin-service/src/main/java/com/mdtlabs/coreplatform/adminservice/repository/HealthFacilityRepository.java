package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @since Dec 26, 2023
 * @author Karthick M
 */
@Repository
public interface HealthFacilityRepository extends JpaRepository<HealthFacility, Long> {

    String GET_HEALTH_FACILITIES = "SELECT hf FROM HealthFacility hf " +
    "WHERE hf.country.id = :countryId " +
    "AND (COALESCE(:tenantIds) is null OR (hf.tenantId IN (:tenantIds))) " +
    "AND (COALESCE(:searchTerm) IS NULL OR (LOWER(hf.name) LIKE CONCAT('%', LOWER(CAST(:searchTerm AS text)), '%'))) " +
    "AND hf.isDeleted = false " +
    "AND hf.isActive = true";

    /**
     * Finds health facility id and tenantId and isDeleted and isActive
     * 
     * @param id
     * @param tenantId
     * @param isDeleted
     * @param isActive
     * @return HealthFacility
     */
    HealthFacility findByIdAndTenantIdAndIsDeletedAndIsActive(Long id, Long tenantId, boolean isDeleted, boolean isActive);

    @Query(value = GET_HEALTH_FACILITIES)
    Page<HealthFacility> getHealthFacilities(@Param("searchTerm") String searchTerm, @Param("countryId") Long countryId, 
                @Param("tenantIds") List<Long> tenantIds,
                                    Pageable pageable);

    /**
     * Finds health facility by id and isDeleted.
     * @param id
     * @return
     */
    HealthFacility findByIdAndIsDeletedFalse(Long id);

    /**
     * Finds health facility countryId and isDeleted.
     * @param countryId
     * @param isDeleted
     * @return List<HealthFacility>
     */
    List<HealthFacility> findByCountryIdAndIsDeleted(Long countryId, boolean isDeleted);

    /**
     * Finds healthfacility by tenants
     * 
     * @param tenantIds
     * @param isDeleted
     * @return List<HealthFacility>
     */
    List<HealthFacility> findByTenantIdInAndIsDeleted(List<Long> tenantIds, boolean isDeleted);

    /**
     * Finds healthfacility by chiefdomId and isDeleted.
     * 
     * @param chiefdomId
     * @param isDeleted
     * @return List<HealthFacility>
     */
    List<HealthFacility> findByChiefdom_IdAndIsDeleted(Long chiefdomId, boolean isDeleted);

    /**
     * Finds all health facility by isDeleted and isActive.
     *
     * @return List<HealthFacility>
     */
    List<HealthFacility> findAllByIsDeletedFalseAndIsActiveTrue();

    /**
     * Finds all health facility by districtId and isDeleted and isActive.
     *
     * @param districtId
     * @return List<HealthFacility>
     */
    List<HealthFacility> findAllByDistrictIdAndIsDeletedFalseAndIsActiveTrue(Long districtId);

    /**
     * Finds health facility by fhirId and isDeleted and isActive.
     *
     * @param fhirId
     * @return HealthFacility
     */
    HealthFacility findByFhirIdAndIsDeletedFalseAndIsActiveTrue(String fhirId);
}
