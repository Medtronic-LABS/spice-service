package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.MedicationDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Classification;
import com.mdtlabs.coreplatform.adminservice.model.entity.DosageForm;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.adminservice.service.MedicationService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * <p>
 * The MedicationController class is a REST controller that handles requests related to Medication.
 * </p>
 *
 * @author Karthick M
 */
@RestController
@RequestMapping("/medication")
public class MedicationController {
    @Autowired
    private MedicationService medicationService;

    private ModelMapper modelMapper = new ModelMapper();

    /**
     * <p>
     * This method is used to add a new medication.
     * </p>
     *
     * @param medications List of medication
     * @return List of medication entities
     */
    @PostMapping("/create")
    public SuccessResponse<Medication> addMedication(@RequestBody List<MedicationDTO> medications) {
        medicationService.createMedication(medications);
        return new SuccessResponse<>(SuccessCode.MEDICATION_SAVE, HttpStatus.CREATED);
    }

    /**
     * <p>
     * Used to update a medication detail like name, etc.,
     * </p>
     *
     * @param medication entity
     * @return Medication Entity
     */
    @PutMapping("/update")
    public SuccessResponse<Medication> updateMedication(@RequestBody MedicationDTO medicationDto) {
        medicationService.updateMedication(medicationDto);
        return new SuccessResponse<>(SuccessCode.MEDICATION_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to retrieve single medication's details using
     * medicationId.
     * </p>
     *
     * @param requestDto - request dto
     * @return Medication Entity
     */
    @PostMapping("/details")
    public SuccessResponse<Medication> getMedicationById(@RequestBody SearchRequestDTO requestDto) {
        return new SuccessResponse<>(SuccessCode.GET_MEDICATION,
                medicationService.getMedicationById(requestDto), HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to retrieve single medication's details using
     * medication name.
     * </p>
     *
     * @param requestDto - request dto
     * @return Medication Entity
     */
    @PostMapping("/getByName")
    public ResponseEntity<Medication> getMedicationByName(@RequestBody  SearchRequestDTO requestDto) {
        return ResponseEntity.ok().body(medicationService.getMedicationByName(requestDto));
    }

    /**
     * <p>
     * This method is used to retreive all medication details.
     * </p>
     *
     * @param requestObject - request dto
     * @return List of Medication Entity
     */
    @PostMapping("/list")
    public SuccessResponse<MedicationDTO> getAllMedications(@RequestBody SearchRequestDTO requestObject) {
        ResponseListDTO<MedicationDTO> medications = medicationService.getAllMedications(requestObject);
        
        return new SuccessResponse<>(SuccessCode.GET_MEDICATIONS, medications.getData(), medications.getTotalCount(),
                HttpStatus.OK);
    }

    /**
     * <p>
     * Used to soft delete a medication.
     * </p>
     *
     * @param requestDto - request dto
     * @return Boolean - true or false
     */
    @PostMapping("/remove")
    public SuccessResponse<Boolean> deleteMedicationById(@RequestBody SearchRequestDTO requestDto) {
        medicationService.deleteMedicationById(requestDto);
        return new SuccessResponse<>(SuccessCode.MEDICATION_STATUS_UPDATE, HttpStatus.OK);
    }

    /**
     * <p>
     * Used to validate a medication.
     * </p>
     *
     * @param medicationDto - entity
     * @return boolean based on validation
     */
    @PostMapping("/validate")
    public ResponseEntity<Boolean> validateMedication(@RequestBody MedicationDTO medicationDto) {
        medicationService.validateMedication(medicationDto);
        return ResponseEntity.ok().body(true);
    }

    /**
     * <p>
     * Used to soft delete a medication.
     * </p>
     *
     * @param requestDto - request dto
     * @return Boolean - true or false
     */
    @PostMapping("/classification-list")
    public SuccessResponse<Classification> getClassifications(@RequestBody SearchRequestDTO requestDto) {
        List<Classification> classifications = medicationService.getClassifications(requestDto.getCountryId());
        return new SuccessResponse<>(SuccessCode.GET_MEDICATION_CLASSIFICATION, classifications, Long.valueOf(classifications.size()),
            HttpStatus.OK);
    }

    /**
     * <p>
     * Used to soft delete a medication.
     * </p>
     *
     * @param requestDto - request dto
     * @return Boolean - true or false
     */
    @PostMapping("/dosageform-list")
    public SuccessResponse<DosageForm> getDosageForms() {
        List<DosageForm> dosageForms = medicationService.getDosageForms();
        return new SuccessResponse<>(SuccessCode.GET_DOSAGE_FORMS, dosageForms, Long.valueOf(dosageForms.size()),
            HttpStatus.OK);
    }

    /**
     * <p>
     * This method is used to retrieve single medication's details using
     * medication name.
     * </p>
     *
     * @param requestDto - request dto
     * @return Medication Entity
     */
    @PostMapping("/search")
    public SuccessResponse<MedicationDTO> searchMedicationByName(@RequestBody SearchRequestDTO requestDto) {
        ResponseListDTO<MedicationDTO> medications = medicationService.searchMedicationByName(requestDto);
        return new SuccessResponse<>(SuccessCode.GET_MEDICATIONS, medications.getData(), medications.getTotalCount(),
                HttpStatus.OK);
    }
}
