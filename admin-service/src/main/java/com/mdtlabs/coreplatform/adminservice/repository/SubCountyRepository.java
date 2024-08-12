package com.mdtlabs.coreplatform.adminservice.repository;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;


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
public interface SubCountyRepository extends JpaRepository<SubCounty, Long> {

    String GET_SUB_COUNTY_BY_COUNTY = "FROM SubCounty as subCounty WHERE subCounty.county.id=:id AND subCounty.isDeleted=false AND subCounty.isActive=true";

    public static String COUNT_ON_COUNTY_ID = "SELECT subCounty.countyId as countyId, COUNT(subCounty.id) "
            + "AS count FROM SubCounty as subCounty WHERE subCounty.countyId in :countyIds AND "
            + "subCounty.isDeleted=false AND subCounty.isActive=:isActive GROUP BY subCounty.countyId";

    public static String GET_BY_COUNTY_ID_AND_COUNTRY_ID = "select subCounty from SubCounty as "
            + "subCounty where subCounty.isDeleted=false AND "
            + " (:countryId is null or subCounty.countryId=:countryId) AND (:countyId "
            + "is null or subCounty.countyId=:countyId) AND subCounty.isActive=:isActive";

    String COUNT_ON_COUNTRY_ID = "SELECT subCounty.countryId as countryId,COUNT(subCounty.id) "
            + "AS count FROM SubCounty as subCounty WHERE subCounty.countryId in :countryIds AND "
            + "subCounty.isDeleted=false AND subCounty.isActive=:isActive GROUP BY subCounty.countryId";

    public static String GET_ALL_SUB_COUNTIES_BY_TENANTS = "select subCounty.name as name, subCounty.tenantId as tenantId,"
            + "subCounty.countryId as countryId, subCounty.id as id, county.name as countyName from SubCounty "
            + "as subCounty left join County county  on subCounty.countyId = county.id "
            + "where (:searchTerm is null or lower(subCounty.name) "
            + " LIKE CONCAT('%',lower(:searchTerm),'%')) AND subCounty.isDeleted=false AND "
            + "(:countryId is null or subCounty.countryId=:countryId) AND (:countyId is null or "
            + "subCounty.countyId=:countyId) AND subCounty.isActive=true";

    public static String GET_ALL_SUB_COUNTIES = "select subCounty from SubCounty "
            + "as subCounty where lower(subCounty.name) "
            + " LIKE CONCAT('%',lower(:searchTerm),'%') AND subCounty.isDeleted=false AND"
            + "(:countryId is null or subCounty.countryId=:countryId) AND (:countyId is null or "
            + "subCounty.countyId=:countyId) AND subCounty.isActive=true ";

    public static String GET_SUB_COUNTY_DETAILS = "select subCounty.name as name, subCounty.tenantId as tenantId,"
            + "subCounty.countryId as countryId, subCounty.id as id, county.name as countyName from SubCounty "
            + "as subCounty left join County county  on subCounty.countyId = county.id "
            + "where subCounty.isDeleted=false AND subCounty.isActive=true AND subCounty.id = :id";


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
    List<SubCounty> findByCountryIdAndCountyIdAndIsDeletedFalse(Long countryId, Long countyId);

    /**
     * <p>
     * This method is used to get a list of map containing county IDs with corresponding count of sub counties that
     * is searched using the given county IDs.
     * </p>
     *
     * @param countyIds {@link List} The list of county IDs associated with the sub counties that
     *                   are being searched is given
     * @param isActive   {@link Boolean} The boolean value that is used to filter the results of the query based
     *                   on whether the sub county has been marked as active or not is given
     * @return {@link List<Map>} A list of map containing key as county IDs and value as count of sub counties
     * for the corresponding county IDs provided is retrieved and returned from the database
     */
    @Query(value = COUNT_ON_COUNTY_ID)
    List<Map<String, Object>> getSubCountyCountByCountyIds(@Param(Constants.COUNTY_IDS) List<Long> countyIds,
                                                                @Param(Constants.IS_ACTIVE) Boolean isActive);

    /**
     * <p>
     * This method is used to find a list of sub counties based on country Id or county Id.
     * </p>
     *
     * @param countryId {@link Long} The ID of the country for which the sub counties
     *                  are being searched is given
     * @param countyId {@link Long} The ID of the country for which the sub counties
     *                  are being searched is given
     * @param isActive  The boolean value that is used to filter the results of the query based
     *                  on whether the sub counties have been marked as active or not is given
     * @return {@link List} The list of sub counties those are not deleted is returned for the
     * given search criteria like country ID, county ID and active status
     */

    @Query(value = GET_BY_COUNTY_ID_AND_COUNTRY_ID)
    List<SubCounty> findByCountryIdAndCountyIdAndIsActive(@Param(Constants.COUNTRY_ID) Long countryId,
                                                                @Param("countyId") Long countyId,
                                                                @Param(Constants.IS_ACTIVE) boolean isActive);


    /**
     * <p>
     * Gets Sub County count by country ids and its active status
     * </p>
     *
     * @param countryIds {@link List}     - Country ids for which the sub county count to be retrieved is given
     * @param isActive {@link Boolean} - Active status of the sub counties that need to be counted is given
     * @return List {@link List} - The sub county count based on country id is retrieved
     */
    @Query(value = COUNT_ON_COUNTRY_ID)
    List<Map<String, Object>> getSubCountyCountByCountryIds(@Param(Constants.COUNTRY_IDS) List<Long> countryIds,
                                                            @Param(Constants.IS_ACTIVE) Boolean isActive);

    /**
     * <p>
     * This method is used to get a list of sub counties based on given name.
     * </p>
     *
     * @param searchTerm {@link String} The term or keyword that is being searched for in the query to
     *                   filter the results is given
     * @param pageable   {@link Pageable} The pagination information that contains information such as the page number,
     *                   page size, sorting criteria, and more is given
     * @return {@link Page<SubCounty>} A Page of sub counties that match the search criteria with applied
     * pagination is retrieved and returned from the database
     */
    @Query(value = GET_ALL_SUB_COUNTIES_BY_TENANTS)
    Page<Map<String, Object>> getSubCounties(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                      @Param(Constants.COUNTRY_ID) Long countryId,
                                      @Param(Constants.COUNTY_ID) Long countyId, Pageable pageable);

    /**
     * <p>
     * This method is used to get a list of sub counties based on given name.
     * </p>
     *
     * @param searchTerm {@link String} The term or keyword that is being searched for in the query to
     *                   filter the results is given
     * @param pageable   {@link Pageable} The pagination information that contains information such as the page number,
     *                   page size, sorting criteria, and more is given
     * @return {@link Page<SubCounty>} A Page of sub counties that match the search criteria with applied
     * pagination is retrieved and returned from the database
     */
    @Query(value = GET_ALL_SUB_COUNTIES)
    Page<SubCounty> findSubCounties(@Param(Constants.SEARCH_TERM_FIELD) String searchTerm,
                                    @Param(Constants.COUNTRY_ID) Long countryId,
                                    @Param(Constants.COUNTY_ID) Long accountId, Pageable pageable);

    /**
     * <p>
     * This method is used to find an non-deleted sub county by given Id and active status.
     * </p>
     *
     * @param id       {@link Long} The ID for which the sub county is being searched is given
     * @param isActive {@link Boolean} The boolean value that is used to filter the results of the query based
     *                 on whether the sub county has been marked as active or not is given
     * @return {@link SubCounty} The non-deleted sub county for the given ID with
     * specified active status is retrieved from the database
     */
    SubCounty findByIdAndIsDeletedFalseAndIsActive(long id, boolean isActive);

    /**
     * <p>
     * This method is used to check the availability of the sub county by its name and ID which
     * has not been deleted.
     * </p>
     *
     * @param name {@link String} The name of the sub county to be searched is given
     * @param id   {@link Long} The ID for which the sub county is being searched is given
     * @return True is returned if the sub county for given name and ID is already available
     * in the database otherwise false
     */
    boolean existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(String name, Long id);

    /**
     * <p>
     * This method is used to get sub county by its name that has not been deleted.
     * </p>
     *
     * @param name {@link String} The name of the sub county to be searched is given
     * @return {@link SubCounty} The non-deleted sub county for the given name (ignoring case) with
     * specified active status is retrieved from the database
     */
    SubCounty findByNameIgnoreCaseAndIsDeletedFalse(String name);

    /**
     * <p>
     * This method is used to get an non-deleted sub county based on its Id,tenantId and isActive status.
     * </p>
     *
     * @param id        {@link Long} The ID for which the sub county is being searched is given
     * @return {@link Map<>} The non-deleted sub county for the given ID and tenant ID with
     * specified active status is retrieved from the database
     */
    @Query(value = GET_SUB_COUNTY_DETAILS)
    Map<String, Object> getSubCountyDetails(@Param(Constants.ID) Long id);

    /**
     * Finds SubCounty by countryId and isDeleted false.
     * 
     * @param countryId
     * @return List<SubCounty>
     */
    List<SubCounty> findByCountryIdAndIsDeletedFalse(Long countryId);
}
