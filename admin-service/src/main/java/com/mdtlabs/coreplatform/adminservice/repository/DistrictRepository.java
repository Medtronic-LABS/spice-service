package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Divya S
 */
@Repository
public interface DistrictRepository extends JpaRepository<District, Long> {

    String GET_DISTRICT = "FROM Chiefdom as chiefdom WHERE (:countryId is null OR chiefdom.country.id=:countryId)"
    + " AND chiefdom.isDeleted=false AND chiefdom.isActive=true";

    @Query(value = GET_DISTRICT)
    List<District> getDistricts(@Param("countryId") Long countryId);
}
