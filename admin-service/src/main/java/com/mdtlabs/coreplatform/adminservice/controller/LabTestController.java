package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.Objects;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.LabTestDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.LabTest;
import com.mdtlabs.coreplatform.adminservice.service.LabTestService;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * <p>
 * The LabTestController class is a REST controller that handles requests related to LabTest.
 * </p>
 *
 * @author Karthick M
 */
@RestController
@RequestMapping("/labtest")
public class LabTestController {
    
     @Autowired
    private LabTestService labTestService;
    
    /**
     * <p>
     * This method is used to add a new Labtest.
     * </p>
     *
     * @param labTestDto - entity
     * @return LabTest Entity.
     */
    @PostMapping("/create")
    public SuccessResponse<LabTest> addLabTest(@RequestBody LabTestDTO labTestDto) {
        Logger.logInfo("In Labtest Controller, creating a new labtest");
        labTestService.createLabTest(labTestDto);
        return new SuccessResponse<>(SuccessCode.LABTEST_SAVE, HttpStatus.CREATED);
    }

    /**
     * <p>
     * This method is used to get list of Labtests under a country.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of LabTest Entities.
     */
    @PostMapping("/list")
    public SuccessResponse<LabTestDTO> getAllLabTests(@RequestBody SearchRequestDTO requestObject) {
        Logger.logInfo("In Labtest Controller, getting labtest list");
        ResponseListDTO<LabTestDTO> response = labTestService.getAllLabTests(requestObject);
        if ((Objects.isNull(response.getTotalCount()) || 0L == response.getTotalCount())) {
            return new SuccessResponse<>(SuccessCode.GET_LABTESTS, response.getData(), null, HttpStatus.OK);
        }
        return new SuccessResponse<>(SuccessCode.GET_LABTESTS, response.getData(), response.getTotalCount(),
            HttpStatus.OK);
    }

    /**
     * <p>
     * Used to soft delete a labtest.
     * </p>
     *
     * @param requestDto Request data containing labtest id.
     * @return Boolean True if labtest removed else false.
     */
    @PostMapping("/remove")
    public SuccessResponse<Boolean> removeLabTest(@RequestBody SearchRequestDTO requestDto) {
        Logger.logInfo("In Labtest Controller, removing a labtest");
        labTestService.removeLabTest(requestDto);
        return new SuccessResponse<>(SuccessCode.LABTEST_DELETE, HttpStatus.OK);
    }

    /**
     * <p>
     * Used to update a labTest detail like name, etc.
     * </p>
     *
     * @param labTest - entity
     * @return labTest Entity
     */
    @PostMapping("/update")
    public SuccessResponse<LabTest> updateLabTest(@RequestBody LabTestDTO labTestDto) {
        Logger.logInfo("In Labtest Controller, updating labtest list");
        labTestService.updateLabTest(labTestDto);
        return new SuccessResponse<>(SuccessCode.LABTEST_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to retrieve single labtest's details using labTestId.
     * </p>
     *
     * @param requestDto Request data containing labtest id.
     * @return LabTest Entity
     */
    @PostMapping("/details")
    public SuccessResponse<LabTest> getLabTestById(@RequestBody SearchRequestDTO requestDto) {
        Logger.logInfo("In Labtest Controller, getting a labtest details");
        return new SuccessResponse<>(SuccessCode.GET_LABTEST, labTestService.getLabTestById(requestDto), HttpStatus.OK);
    }

    // /**
    //  * <p>
    //  * This method is used to retrieve single labtest results details using
    //  * labTestId.
    //  * </p>
    //  *
    //  * @param labTestId - lab test id
    //  * @return LabTest Entity
    //  */
    // @GetMapping("/labtest-result/{id}")
    // public List<LabTestResultDTO> getLabTestResultsById(@PathVariable(value = Constants.ID) long labTestId) {
    //     Logger.logInfo("In Labtest Controller, getting a labtest results");
    //     return labTestService.getLabTestResultsById(labTestId);
    // }

    // /**
    //  * <p>
    //  * Validates the labTest.
    //  * </p>
    //  *
    //  * @param labTest - entity
    //  * @return Boolean - true or false
    //  */
    // @GetMapping("/validate")
    // public SuccessResponse<Boolean> validateLabTest(@Valid @RequestBody LabTestDTO labTestDto) {
    //     Logger.logInfo("In Labtest Controller, validating a labtest");
    //     labTestService.validateLabTest(modelMapper.map(labTestDto, LabTest.class));
    //     return new SuccessResponse<>(SuccessCode.LABTEST_VALIDATE, HttpStatus.OK);
    // }

    // /**
    //  * <p>
    //  * Gets single LabTest Entity based on the labTest name and countryId.
    //  * </p>
    //  *
    //  * @param searchRequestDto - search request dto
    //  * @return LabTest Entity
    //  */
    // @PostMapping("/patient-labtest/get-by-name")
    // public ResponseEntity<LabTest> getLabTestbyName(@RequestBody SearchRequestDTO searchRequestDto) {
    //     Logger.logInfo("In Labtest Controller, getting a labtest");
    //     return ResponseEntity.ok()
    //         .body(labTestService.getLabTestbyName(searchRequestDto.getSearchTerm(), searchRequestDto.getCountryId()));
    // }

    // /**
    //  * <p>
    //  * Get a List of LabTest based on list of labtest Ids.
    //  * </p>
    //  *
    //  * @param labTestIds - set of lab test ids
    //  * @return List of LabTest Entity.
    //  */
    // @PostMapping("/patient-labtest/get-list-by-ids")
    // public ResponseEntity<List<LabTest>> getLabTestsById(@RequestBody Set<Long> labTestIds) {
    //     Logger.logInfo("In Labtest Controller, getting labtest list");
    //     return ResponseEntity.ok().body(labTestService.getLabTestsById(labTestIds));
    // }


}
