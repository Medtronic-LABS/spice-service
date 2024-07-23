package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;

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
public interface CountyRepository extends JpaRepository<County, Long> {

    public static final String GET_COUNTY_LIST = "SELECT county FROM County as county"
            + " WHERE county.countryId=:countryId "
            + " AND county.isDeleted=false and county.isActive=true "
            + " AND (:searchTerm is null or lower(county.name) LIKE CONCAT('%',lower(:searchTerm),'%'))";

    public static final String GET_DEACTIVATED_COUNTIES = "SELECT county FROM County AS county WHERE "
            + " (:searchTerm IS null OR lower(county.name) LIKE CONCAT('%',lower(:searchTerm),'%')) "
            + " AND (:countryId IS NULL or county.countryId=:countryId) AND county.isActive=false AND "
            + " county.isDeleted = false";

    String COUNT_BY_COUNTRY_IDS = "SELECT county.countryId as countryId, COUNT(county.id) AS count "
            + "FROM County as county WHERE countryId in :ids AND county.isDeleted=false AND "
            + "county.isActive=:isActive GROUP BY countryId";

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
    List<District> findByCountryIdAndIsDeletedFalse(Long countryId);

    /**
     * <p>
     * This method is used to get the page of counties for the given search term with provided pagination.
     * </p>
     *
     * @param searchTerm {@link String} The term or keyword that is being searched for in the query to
     *                   filter the results is given
     * @param countryId  {@link Long} The ID of the country associated with the counties that
     *                   are being searched is given
     * @param pageable   {@link Pageable} The pagination information that contains information such as the page number,
     *                   page size, sorting criteria, and more is given
     * @return {@link Page<County>} A Page of non-deleted and active counties that match the search criteria with applied
     * pagination is retrieved and returned from the database
     */
    @Query(value = GET_COUNTY_LIST)
    public Page<County> findCountyList(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                       @Param(Constants.COUNTRY_ID) Long countryId, Pageable pageable);

    /**
     * <p>
     * This method is used to get an county by tenant ID, active status and deletion status.
     * </p>
     *
     * @param id        {@link Long} The ID of the county that need to be retrieved is given
     * @param tenantId  {@link Long} The tenant ID of the county that need to be retrieved is given
     * @param isActive  The boolean value that is used to filter the results of the query based
     *                  on whether the county has been marked as active or not is given
     * @param isDeleted The boolean value that is used to filter the results of the query based
     *                  on whether the county has been marked as deleted or not is given
     * @return {@link County} The county for the given tenant ID, active status and deletion status is
     * retrieved from the database and returned
     */
    public County findByIdAndTenantIdAndIsActiveAndIsDeleted(Long id, Long tenantId, boolean isActive,
                                                              boolean isDeleted);

    /**
     * <p>
     * This method is used to get a county for the given ID and deletion status.
     * </p>
     *
     * @param id        The ID for which the county is being searched is given
     * @param isDeleted The boolean value that is used to filter the results of the query based
     *                  on whether the county has been marked as deleted or not is given
     * @return {@link County} The county is returned for the given search criteria like ID and isDeleted status
     */
    public County findByIdAndIsDeleted(long id, boolean isDeleted);

    /**
     * <p>
     * This method is used to check the availability of the county by its name and ID which
     * has not been deleted.
     * </p>
     *
     * @param name {@link String} The name of the county to be searched is given
     * @param id   {@link Long} The ID for which the county is being searched is given
     * @return True is returned if the county for given name and ID is already available
     * in the database otherwise false
     */
    public boolean existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(String name, Long id);

    /**
     * <p>
     * This method is used to get list of county for the provided tenant ID and active status.
     * </p>
     *
     * @param tenantId {@link Long} The tenant ID of the county that need to be retrieved is given
     * @param isActive The boolean value that is used to filter the results of the query based
     *                 on whether the county has been marked as active or not is given
     * @return {@link County} The non-deleted county which is either active or inactive for the given tenant ID is
     * retrieved from the database and returned
     */
    public County findByTenantIdAndIsDeletedFalseAndIsActive(Long tenantId, boolean isActive);

    /**
     * <p>
     * This method is used to get the page of  deactivated counties for the given search term with provided pagination.
     * </p>
     *
     * @param searchTerm {@link String} The term or keyword that is being searched for in the query to
     *                   filter the results is given
     * @param countryId  {@link Long} The ID of the country associated with the counties that
     *                   are being searched is given
     * @param pageable   {@link Pageable} The pagination information that contains information such as the page number,
     *                   page size, sorting criteria, and more is given
     * @return {@link Page<County>} A Page of non-deleted and active counties that match the search criteria with applied
     * pagination is retrieved and returned from the database
     */
    @Query(value = GET_DEACTIVATED_COUNTIES)
    public Page<County> getDeactivatedCounties(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                                @Param(Constants.COUNTRY_ID) Long countryId, Pageable pageable);

    /**
     * <p>
     * Gets County count by country ids and its active status
     * </p>
     *
     * @param ids      {@link List}     - Country ids for which the county count to be retrieved is given
     * @param isActive {@link Boolean} - Active status of the counties that need to be counted is given
     * @return List {@link List} - The county count based on country id is retrieved
     */
    @Query(value = COUNT_BY_COUNTRY_IDS)
    List<Map<String, Object>> getCountyCountByCountryIds(List<Long> ids, Boolean isActive);
}
