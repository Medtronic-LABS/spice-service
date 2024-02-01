package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;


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
public interface VillageRepository extends JpaRepository<Village, Long> {

    String GET_VILLAGES = "FROM Village as village WHERE (:countryId is null OR village.country.id=:countryId)"
    + " AND (:districtId is null OR village.district.id=:districtId) AND (:chiefdomId is null OR village.chiefdom.id=:chiefdomId)"
    + " AND (:healthFacilityId is null OR village.healthFacility.id=:healthFacilityId)"
    + " AND village.isDeleted=false AND village.isActive=true";

    String GET_VILLAGES_BY_COUNTRY = "FROM Village as village WHERE (:countryId is null OR village.country.id=:countryId)"
    + " AND village.isDeleted=false AND village.isActive=true";

    List<Village> findByIdInAndIsDeletedAndIsActive(List<Long> linkedVillageIds, boolean b, boolean c);

    List<Village> findByIsDeletedFalseAndIsActiveTrue();

    Village findByIdAndIsDeletedFalseAndIsActiveTrue(Long id);

    @Query(value = GET_VILLAGES)
    List<Village> getVillages(@Param("countryId") Long countryId, @Param("districtId") Long districtId, @Param("chiefdomId") Long chiefdomId, @Param("healthFacilityId") Long healthFacilityId);

    @Query(value = GET_VILLAGES_BY_COUNTRY)
    Page<Village> getVillagesByCountry(@Param("countryId") Long countryId, Pageable pageable);
}
