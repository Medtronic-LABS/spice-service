package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;

/**
 * Repository for Division entity (Country → Division → District).
 * Used for region upload and region-details queries.
 *
 * @see com.mdtlabs.coreplatform.commonservice.common.model.entity.Division
 */
@Repository
public interface DivisionRepository extends JpaRepository<Division, Long> {

    /**
     * Finds divisions by country ID that are active and not deleted.
     *
     * @param countryId the country ID
     * @return list of divisions
     */
    List<Division> findByCountryIdAndIsDeletedFalseAndIsActiveTrue(Long countryId);

    /**
     * Finds all active divisions that are not deleted.
     *
     * @return list of active divisions
     */
    List<Division> findByIsDeletedFalseAndIsActiveTrue();

    /**
     * Finds a division by country ID and name (case-insensitive), active and not deleted.
     * Used for duplicate check during region upload.
     *
     * @param countryId the country ID
     * @param name      the division name
     * @return the division if found, null otherwise
     */
    Division findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(Long countryId, String name);

    /**
     * Upload identity for community division: {@code (countryId, code)}.
     * Backstopped by unique index {@code division_code_country_active_uidx}.
     */
    Division findByCountryIdAndCodeAndIsDeletedFalseAndIsActiveTrue(Long countryId, String code);

    /**
     * All active division options, ordered by name. Not scoped to the caller's assigned region.
     *
     * @return id/name options (parentId is null)
     */
    @Query("SELECT new com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO(d.id, d.name) "
            + "FROM Division d WHERE d.isDeleted = false AND d.isActive = true ORDER BY d.name")
    List<RegionOptionDTO> findAllRegionOptions();

    /**
     * Whether an active, non-deleted division exists with the given ID.
     *
     * @param id division ID
     * @return true if present
     */
    boolean existsByIdAndIsDeletedFalseAndIsActiveTrue(Long id);
}
