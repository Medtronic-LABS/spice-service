package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.SubCountyRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;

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
     * This method is used to get a list of map containing county IDs with corresponding count of sub counties that
     * is searched using the given county IDs.
     * </p>
     *
     * @param countyIds {@link List} The list of county IDs associated with the sub counties that
     *                   are being searched is given
     * @return {@link Map} A map containing key as county IDs and value as count of sub counties
     * for the corresponding county IDs provided is returned
     */
    List<Map<String, Object>> getSubCountyCountByCountyIds(List<Long> countyIds, Boolean isActive);

    /**
     * <p>
     * This method is used to activate or deactivate an sub county by its ID.
     * </p>
     *
     * @param countryId  {@link Long} The countyId used to get the county based on the country id
     * @param countyId  {@link Long} The accountId for which the sub county is being searched is given
     * @param isActive {@link Boolean} The boolean value indicating whether the sub county is active or not is given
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

    /**
     * <p>
     * This method is used to get list of  sub counties and count as ResponseListDTO using the given request.
     * </p>
     *
     * @param requestDto {@link SearchRequestDTO} The search request contains necessary information
     *                   to get the list of sub county DTOs is given
     * @return {@link ResponseListDTO} The retrieved list of sub county DTOs and total count for the
     * given search request is returned
     */
    public ResponseListDTO<SubCountyDTO> getAllSubCounties(SearchRequestDTO requestDto);

    /**
     * <p>
     * This method is used to get list of sub counties and count as ResponseListDTO using the given request.
     * </p>
     *
     * @param requestDto {@link SearchRequestDTO} The search request contains necessary information
     *                   to get the list of sub county DTOs is given
     * @return {@link ResponseListDTO} The retrieved list of sub counties DTOs and total count for the
     * given search request is returned
     */
    public ResponseListDTO<SubCountyDTO> getSubCountyList(SubCountyRequestDTO requestDto);

    /**
     * <p>
     * This method is used to update a existing sub county using the sub county Dto.
     * </p>
     *
     * @param subCounty {@link SubCounty} The sub county dto that contains necessary information
     *                      to update sub county is given
     * @return {@link SubCounty} The sub county is updated using the provided sub county
     * details and returned
     */
    public SubCounty updateSubCounty(SubCounty subCounty);

    /**
     * <p>
     * This method is used to update a existing sub county using the sub county Dto.
     * </p>
     *
     * @param subCounty {@link SubCounty} The sub county dto that contains necessary information
     *                      to update sub county is given
     * @return {@link SubCounty} The sub county is updated using the provided sub county
     * details and returned
     */
    public SubCounty createSubCounty(SubCounty subCounty);
    
    /**
     * <p>
     * This method is used to get list of sub county details based on given request
     * </p>
     *
     * @param searchRequestDTO {@link SearchRequestDTO} The search request contains necessary information
     *                   to get the list of sub county details is given
     * @return {@link SubCountyDTO} The retrieved list of sub county details
     * for the given request is returned
     */
    public SubCountyDTO getSubCountyDetails(SearchRequestDTO searchRequestDTO);
}
