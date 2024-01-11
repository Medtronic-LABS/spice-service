package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.LabTestDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.LabTest;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * <p>
 * This an interface class for organization module you can implemented this class in any
 * class.
 * </p>
 *
 * @author Karthick M created on Dec 30, 2023
 */
public interface LabTestService {

    /**
     * <p>
     * This method is used to add a new Labtest.
     * </p>
     *
     * @param labTest - lab test entity
     * @return Labtest Entity
     */
    public LabTest createLabTest(LabTestDTO labTest);

    /**
     * <p>
     * Used to retrieve list of all LabTests in a country.
     * </p>
     *
     * @param requestDto - entity
     * @return List of LabTest entities.
     */
    public ResponseListDTO<LabTestDTO> getAllLabTests(SearchRequestDTO requestDto);


    /**
     * <p>
     * This method is used to update the status of a labtest which is soft deleted.
     * </p>
     *
     * @param status     - status
     * @param requestDto - entity
     * @return Boolean - true or false
     */
    public boolean removeLabTest(SearchRequestDTO requestDto);

    /**
     * <p>
     * This method is used to update a labTest details like name.
     * </p>
     *
     * @param labTest - labtest entity
     * @return labTest Entity
     */
    public LabTest updateLabTest(LabTestDTO labTest);

    /**
     * <p>
     * This method retrieves a single labtest's details.
     * </p>
     *
     * @param requestDto - Request object containing labtest id.
     * @return Medication Entity
     */
    public LabTest getLabTestById(SearchRequestDTO requestDto);

    /**
     * <p>
     * Used to validate labtest details.
     * </p>
     *
     * @param labTest - entity
     * @return boolean - true or false
     */
    public Boolean validateLabTest(LabTestDTO labTest);
}
