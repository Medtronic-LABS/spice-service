package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.entity.Classification;

/**
 * <p>
 * This is the repository class for communicate link between server side and
 * database. This class used to perform all the role module action in database.
 * In query annotation (nativeQuery = true) the below query perform like SQL.
 * Otherwise its perform like HQL default value for nativeQuery FALSE
 * </p>
 *
 * @author Karthick M
 */
@Repository
public interface ClassificationRepository extends JpaRepository<Classification, Long> {

    String GET_CLASSIFICATIONS = "From Classification as classification where classification.country.id=:countryId" 
    + " AND isDeleted = false";

    @Query(value = GET_CLASSIFICATIONS)
    List<Classification> getClassifications(@Param("countryId") Long countryId);
}
