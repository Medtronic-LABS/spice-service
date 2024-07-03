package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.LabTestCustomizationDTO;
import com.mdtlabs.coreplatform.adminservice.service.LabTestCustomizationService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * <p>
 * Controller class for LabTestCustomization.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Jun 20, 2024
 */
@RestController
@RequestMapping("/lab-test-customization")
public class LabTestCustomizationController {

    @Autowired
    private LabTestCustomizationService labTestCustomizationService;

    /**
     * Create a new LabTestCustomization.
     *
     * @param labTestCustomizationDTO The DTO containing the details of the LabTestCustomization to be created.
     * @return The created LabTestCustomizationDTO wrapped in a SuccessResponse.
     */
    @PostMapping("/create")
    public SuccessResponse<LabTestCustomizationDTO> createLabTestCustomization(@RequestBody LabTestCustomizationDTO labTestCustomizationDTO) {
        return new SuccessResponse<>(SuccessCode.LABTEST_SAVE,
                labTestCustomizationService.createLabTestCustomization(labTestCustomizationDTO),
                HttpStatus.CREATED);
    }

    /**
     * Retrieve a LabTestCustomization based on the provided search criteria.
     *
     * @param requestDTO The DTO containing the search criteria.
     * @return The retrieved LabTestCustomizationDTO wrapped in a SuccessResponse.
     */
    @PostMapping("/get")
    public SuccessResponse<LabTestCustomizationDTO> getLabTestCustomization(@RequestBody SearchRequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GET_LABTEST,
                labTestCustomizationService.getLabTestCustomization(requestDTO),
                HttpStatus.OK);
    }

    @PostMapping("/get-by-unique-name")
    public SuccessResponse<LabTestCustomizationDTO> getLabTestCustomizationByUniqueName(@RequestBody SearchRequestDTO requestDTO) {
        return new SuccessResponse<>(SuccessCode.GET_LABTEST,
                labTestCustomizationService.getLabTestCustomizationByUniqueName(requestDTO),
                HttpStatus.OK);
    }

    /**
     * Retrieve a list of LabTestCustomization based on the provided search criteria.
     *
     * @param requestDTO The DTO containing the search criteria.
     * @return A list of retrieved LabTestCustomizationDTOs wrapped in a SuccessResponse.
     */
    @PostMapping("/list")
    public SuccessResponse<LabTestCustomizationDTO> listLabTestCustomization(@RequestBody SearchRequestDTO requestDTO) {
        ResponseListDTO<LabTestCustomizationDTO> labTestCustomizationDTOs =
                labTestCustomizationService.listLabTestCustomization(requestDTO);
        return new SuccessResponse<>(SuccessCode.GET_LABTESTS,
                labTestCustomizationDTOs.getData(),
                labTestCustomizationDTOs.getTotalCount(),
                HttpStatus.OK);
    }

    /**
     * Update a LabTestCustomization.
     *
     * @param labTestCustomizationDTO The DTO containing the updated details of the LabTestCustomization.
     * @return The updated LabTestCustomizationDTO wrapped in a SuccessResponse.
     */
    @PostMapping("/update")
    public SuccessResponse<LabTestCustomizationDTO> updateLabTestCustomization(@RequestBody LabTestCustomizationDTO labTestCustomizationDTO) {
        return new SuccessResponse<>(SuccessCode.LABTEST_UPDATE,
                labTestCustomizationService.updateLabTestCustomization(labTestCustomizationDTO),
                HttpStatus.ACCEPTED);
    }

    /**
     * Delete a LabTestCustomization based on the provided search criteria.
     *
     * @param requestDTO The DTO containing the search criteria.
     * @return A SuccessResponse indicating the deletion was successful.
     */
    @PostMapping("/delete")
    public SuccessResponse<Boolean> deleteLabTestCustomization(@RequestBody SearchRequestDTO requestDTO) {
        labTestCustomizationService.deleteLabTestCustomization(requestDTO);
        return new SuccessResponse<>(SuccessCode.LABTEST_DELETE, Boolean.TRUE, HttpStatus.OK);
    }

    /**
     * Fetches all FHIR resources.
     *
     * @return a list of all FHIR resources as strings.
     */
    @PostMapping("/fhir-resources")
    public List<String> getAllFhirResources() {
        return labTestCustomizationService.getAllFhirResources();
    }

    /**
     * Fetches keys for a specific FHIR resource.
     *
     * @param resource the name of the FHIR resource for which keys are to be fetched.
     * @return a list of keys for the specified FHIR resource.
     * @throws ClassNotFoundException if the specified FHIR resource is not found.
     */
    @PostMapping("/fhir-resources/{resource}")
    public List<Map<String, String>> getKeysForFhirResource(@PathVariable String resource) throws ClassNotFoundException {
        return labTestCustomizationService.getKeysForFhirResource(resource);
    }
}
