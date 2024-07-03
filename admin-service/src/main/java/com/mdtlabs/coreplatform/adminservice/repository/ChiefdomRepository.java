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
 * database. This class used to perform all the Chiefdom module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Karthick Murugesan Created on Jan 22, 2024
 */
@Repository
public interface ChiefdomRepository extends JpaRepository<Chiefdom, Long> {

    String GET_CHIEFDOM_BY_DISTRICT = "FROM Chiefdom as chiefdom WHERE chiefdom.district.id=:id AND chiefdom.isDeleted=false AND chiefdom.isActive=true";

    /**
     * Finds chiefdoms by country and district without including deleted entities.
     * <p>
     * This method queries the database for chiefdoms that belong to a specific country and district,
     * excluding any chiefdoms that have been marked as deleted. It ensures that only active chiefdoms
     * are considered in the search, enhancing data integrity and relevance of the search results.
     * </p>
     *
     * @param countryId  The ID of the country to which the chiefdoms belong.
     * @param districtId The ID of the district within the specified country.
     * @return A list of {@link Chiefdom} entities that match the given country and district IDs and are not marked as deleted.
     */
    List<Chiefdom> findByCountryIdAndDistrictIdAndIsDeletedFalse(Long countryId, Long districtId);

}
