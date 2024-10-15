package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * StaticDataController provides endpoints for getting static data like forms, etc.
 * It interacts with the service layer to perform necessary business logic and
 * returns appropriate responses to the client
 */
@RestController
@RequestMapping(value = "/static-data")
@Validated
public class StaticDataController {

    @Autowired
    private StaticDataService staticDataService;

    /**
     * Gets a user static data
     *
     * @return SuccessResponse<StaticUserDataResponseDTO>
     */
    @PostMapping("/user-data")
    public SuccessResponse<StaticUserDataResponseDTO> getUserStatiCData() {

        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getUserStaticData(), HttpStatus.OK);
    }

    /**
     * It provides end point to get the form data of workflow.
     *
     * @return SuccessResponse<List < FormMetaDTO>> Response of the end point.
     */
    @PostMapping("/form-data")
    public SuccessResponse<List<FormMetaDTO>> getFormData(@RequestBody SearchRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getWorkflowFormDataForStaticData(request.getWorkflowIds()), HttpStatus.OK);
    }

    /**
     * It provides end point to get the meta data of workflow.
     *
     * @return SuccessResponse<List < FormMetaDTO>> Response of the end point.
     */
    @PostMapping("/meta-data")
    public SuccessResponse<StaticMetaDataResponseDTO> getMetaData(@RequestBody SearchRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA,
                staticDataService.getMetadata(request.getMetaNames(), null), HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for both above and under 5Y patients.
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/iccm-abovefive")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaData() {
        List<String> metaNames = List.of(Constants.SYSTEMIC_EXAMINATION, Constants.DIAGNOSIS, Constants.PRESENTING_COMPLAINTS,
                Constants.MEDICAL_SUPPLIES, Constants.COST, Constants.PATIENT_STATUS, Constants.DOSAGE_FREQUENCY);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.ABOVE_FIVE_YEARS),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for both above and under 5Y patients.
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/iccm-under-two-months")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForICCMUnderTwoMonths() {
        List<String> metaNames = List.of(Constants.EXAMINATION, Constants.DIAGNOSIS, Constants.PATIENT_STATUS,
                Constants.COUNSELLED_ON, Constants.DOSAGE_FREQUENCY, Constants.IMMUNISATION_STATUS);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.UNDER_TWO_MONTHS),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for both above and under 5Y patients.
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/iccm-under-five-years")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForICCMUnderFiveYears() {
        List<String> metaNames = List.of(Constants.EXAMINATION, Constants.SYSTEMIC_EXAMINATION,
                Constants.SYMPTOMS_BY_CATEGORY, Constants.DOSAGE_FREQUENCY, Constants.DIAGNOSIS,
                Constants.PATIENT_STATUS, Constants.IMMUNISATION_STATUS, Constants.MUAC);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.UNDER_FIVE_YEARS),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for mother and neonate ANC .
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-neonate-anc")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherNeonateANC() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.OBSTETRIC_EXAMINATION,
                Constants.PREGNANCY_HISTORY, Constants.PATIENT_STATUS, Constants.BLOOD_GROUP,
                Constants.DOSAGE_FREQUENCY, Constants.DIAGNOSIS);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.ANC_REVIEW),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for mother and neonate PNC Mother.
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-neonate-pnc-mother")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherNeonatePNCMother() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.SYSTEMIC_EXAMINATION,
                Constants.DOSAGE_FREQUENCY, Constants.DIAGNOSIS, Constants.PATIENT_STATUS);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.PNC_MOTHER_REVIEW),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for mother and neonate PNC Baby.
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-neonate-pnc-baby")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherNeonatePNCBaby() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.OBSTETRIC_EXAMINATION,
                Constants.PATIENT_STATUS, Constants.DOSAGE_FREQUENCY);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.PNC_CHILD_REVIEW),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static metadata for mother delivery.
     *
     * @return SuccessResponse<List < StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-delivery")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherDelivery() {
        List<String> metaNames = List.of(Constants.DELIVERY_AT, Constants.DELIVERY_BY, Constants.DELIVERY_TYPE,
                Constants.DELIVERY_STATUS, Constants.NEONATE_OUTCOME, Constants.RISK_FACTORS,
                Constants.CONDITION_OF_MOTHER, Constants.NEONATE_OUTCOME, Constants.MOTHER_DELIVERY_STATUS,
                Constants.SYMPTOMS_BY_CATEGORY, Constants.SYMPTOMS_BY_CATEGORY, Constants.DOSAGE_FREQUENCY,
                Constants.STATE_OF_PERINEUM);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.MOTHER_DELIVERY_REVIEW),
                HttpStatus.OK);
    }

    /**
     * Fetches mobile users and facilities data.
     *
     * @return SuccessResponse<StaticUserDataResponseDTO> - The response object containing the status code,
     * the data (mobile users and facilities), and the HTTP status.
     */
    @PostMapping("/meta-data/users-and-facilities")
    public SuccessResponse<StaticUserDataResponseDTO> getMobileUsersAndFacilities() {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMobileUsersAndFacilities(), HttpStatus.OK);
    }

    /**
     * To get All diagnosis without any specific Type.
     *
     * @return list
     */
    @PostMapping("/patient/diagnosis")
    public SuccessResponse<List<DiseaseCategoryDTO>> getAllDiagnosis() {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getAllDiagnosis(), HttpStatus.OK);
    }
}
