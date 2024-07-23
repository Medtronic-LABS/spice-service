package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.adminservice.model.dto.CountyDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.CountyListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountyRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;

/**
 * <p>
 * CountyService is defining an interface called "CountyService" which contains several
 * methods for managing user counties.
 * </p>
 *
 * @author Gopinath created on July 15, 2024
 */
public interface CountyService {

    /**
     * <p>
     * This method is used to retrieve a list of counties based on a search request.
     * </p>
     *
     * @param searchRequestDto {@link SearchRequestDTO} The search request contains necessary information
     *                         to get the list of counties is given
     * @return {@link ResponseListDTO} The response list DTO containing retrieved list of counties
     * and total count is returned
     */
    public ResponseListDTO<CountyDTO> getCounties(SearchRequestDTO searchRequestDto);

    /**
     * <p>
     * This method is used to get list of county details with child organization counts.
     * </p>
     *
     * @param searchRequestDto {@link SearchRequestDTO} The search request contains necessary information
     *                   to get the list of counties is given
     * @return {@link ResponseListDTO} The response list DTO containing retrieved list of counties
     * and total count is returned
     */
    public ResponseListDTO<CountyListDTO> getCountyList(SearchRequestDTO searchRequestDto);

    /**
     * <p>
     * This method is used to get list of county details based on given request
     * </p>
     *
     * @param searchRequestDto {@link SearchRequestDTO} The search request contains necessary information
     *                         to get the list of county details is given
     * @return {@link SearchRequestDTO} The retrieved list of county details for given request is returned
     */
    public CountyDTO getCountyDetails(SearchRequestDTO searchRequestDto);

    /**
     * <p>
     * This method is used to create a new county using the accountWorkflowDto data.
     * </p>
     *
     * @param countyRequestDTO {@link CountyRequestDTO} The county workflow dto that contains
     *                           necessary information to create county is given
     * @return {@link County} The county which is created for given county details is returned
     */
    public County createCounty(CountyRequestDTO countyRequestDTO);

    /**
     * <p>
     * This method is used to update a existing county using the accountWorkflowDto data.
     * </p>
     *
     * @param countyRequestDTO {@link CountyRequestDTO} The county workflow dto that contains
     *                           necessary information to update county is given
     * @return {@link County} The county which is updated for given county details is returned
     */
    public County updateCounty(CountyRequestDTO countyRequestDTO);

    /**
     * <p>
     * This method is used to activate an county based on the provided request DTO.
     * </p>
     *
     * @param countyRequestDTO {@link CountyRequestDTO} The request contains necessary information to activate or
     *                   deactivate the list of counties is given
     * @return {@link Boolean} A boolean indicating whether the county is activated or Deactivated is returned
     */
    public Boolean activateOrDeactivateCounty(CountyRequestDTO countyRequestDTO);

    /**
     * <p>
     * This method is used to retrieve a list of deactivated counties based on a search request.
     * </p>
     *
     * @param searchRequestDto {@link SearchRequestDTO} The search request contains necessary information
     *                         to get the list of counties is given
     * @return {@link ResponseListDTO} The response list DTO containing retrieved list of counties
     * and total count is returned
     */
    public ResponseListDTO<CountyDTO> getDeactivatedCounties(SearchRequestDTO searchRequestDto);


    /**
     * <p>
     * Gets County count by country ids and its active status
     * </p>
     *
     * @param ids      {@link List}     - Country ids for which the county count to be retrieved is given
     * @param isActive {@link Boolean} - Active status of the counties that need to be counted is given
     * @return List {@link List} - The county count based on country id is retrieved
     */
    List<Map<String, Object>> getCountyCountByCountryIds(List<Long> ids, Boolean isActive);
}
