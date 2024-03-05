package com.mdtlabs.coreplatform.adminservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.adminservice.model.entity.LabTest;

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
public interface LabTestRepository extends JpaRepository<LabTest, Long>{

    String GET_ALL_LABTESTS = "select labtest from LabTest as labtest where "
        + "(:countryId is null or labtest.countryId=:countryId) AND labtest.isDeleted=false"
        + " and labtest.tenantId=:tenantId and (COALESCE(:searchTerm) is null or "
        + "lower(labtest.name) LIKE CONCAT('%',lower(CAST(:searchTerm AS text)),'%')) ORDER BY labtest.updatedAt desc ";


    LabTest findByCountryIdAndNameAndIsDeletedAndTenantId(Long countryId, String name, boolean b, Long tenantId);

    /**
     * <p>
     * Used to retrieve all the labtests in a country.
     * </p>
     *
     * @param countryId - country id
     * @param pageable  - pageable
     * @return List of LabTest entities.
     */
    @Query(value = GET_ALL_LABTESTS)
    public Page<LabTest> getAllLabTests(@Param("searchTerm") String searchTerm,
            @Param("countryId") Long countryId, @Param("tenantId") Long tenantId,
            Pageable pageable);

    LabTest findByIdAndIsDeletedAndTenantId(Long id, Boolean booleanFalse, Long tenantId);


    
}
