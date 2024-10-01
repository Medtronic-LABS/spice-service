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
 * database. This class used to perform all the District module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Divya S
 */
@Repository
public interface DistrictRepository extends JpaRepository<District, Long> {

    /**
     * Finds districts by country ID, excluding those marked as deleted.
     * <p>
     * This method retrieves a list of District entities based on the provided country ID,
     * ensuring that only those not marked as deleted are included. It is particularly useful
     * for operations requiring the retrieval of active districts within a specific country.
     * </p>
     *
     * @param countryId The ID of the country for which districts are to be retrieved.
     * @return A list of District entities that belong to the specified country and are not marked as deleted.
     */
    List<District> findByCountryIdAndIsDeletedFalseAndIsActiveTrue(Long countryId);

}
