package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;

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
public interface ChiefdomRepository extends JpaRepository<Chiefdom, Long> {

    String GET_CHIEFDOM_BY_DISTRICT = "FROM Chiefdom as chiefdom WHERE chiefdom.district.id=:id AND chiefdom.isDeleted=false AND chiefdom.isActive=true";

    String GET_CHIEFDOM_BY_COUNTRY = "FROM Chiefdom as chiefdom WHERE (:countryId is null OR chiefdom.country.id=:countryId)"
    + " AND (:districtId is null OR chiefdom.district.id=:districtId)"
    + " AND chiefdom.isDeleted=false AND chiefdom.isActive=true";

    @Query(value = GET_CHIEFDOM_BY_COUNTRY)
    List<Chiefdom> getChiefdoms(@Param("countryId") Long countryId, @Param("districtId") Long districtId);

}
