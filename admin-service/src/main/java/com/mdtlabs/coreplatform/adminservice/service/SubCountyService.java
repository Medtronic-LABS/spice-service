package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * The SubCountyService is a interface that defines CRUD related to to SubCounty entity.
 * </p>
 *
 * @author Divya S
 */
public interface SubCountyService {

    /**
     * <p>
     * This method is used to get a list of map containing county IDs with corresponding count of operating units that
     * is searched using the given county IDs.
     * </p>
     *
     * @param countyIds {@link List} The list of county IDs associated with the operating units that
     *                   are being searched is given
     * @return {@link Map} A map containing key as county IDs and value as count of operating units
     * for the corresponding county IDs provided is returned
     */
    List<Map<String, Object>> getSubCountyCountByCountyIds(List<Long> countyIds, Boolean isActive);

    /**
     * <p>
     * This method is used to activate or deactivate an operating unit by its ID.
     * </p>
     *
     * @param countryId  {@link Long} The countyId used to get the county based on the country id
     * @param countyId  {@link Long} The accountId for which the operating unit is being searched is given
     * @param isActive {@link Boolean} The boolean value indicating whether the operating unit is active or not is given
     */
    List<Long> activateOrDeactivateSubCounties(Long countryId, Long countyId, boolean isActive);

    /**
     * <p>
     * Gets Sub County count by country ids and its active status
     * </p>
     *
     * @param countryIds {@link List}     - Country ids for which the sub county count to be retrieved is given
     * @param isActive {@link Boolean} - Active status of the sub counties that need to be counted is given
     * @return List {@link List} - The sub county count based on country id is retrieved
     */
    List<Map<String, Object>> getSubCountyCountByCountryIds(List<Long> countryIds, Boolean isActive);
}
