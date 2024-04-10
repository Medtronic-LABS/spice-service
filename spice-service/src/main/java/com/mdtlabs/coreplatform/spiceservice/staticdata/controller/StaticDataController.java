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
 *
 */
@RestController
@RequestMapping(value = "/static-data")
@Validated
public class StaticDataController {

    @Autowired
    private StaticDataService staticDataService;

    /**
     * It provides end point to get the form data of the cbs clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/cbs-formdata")
    public FormMetaDTO getCBSFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.CBS, Constants.HOUSEHOLD_MEMBER_REGISTER);
    }

    /**
     * It provides end point to get the form data of the iccm clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/iccm-formdata")
    public FormMetaDTO getICCMFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.ICCM, Constants.HOUSEHOLD_MEMBER_REGISTER);
    }

    /**
     * It provides end point to get the form data of the ncd clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/ncd-formdata")
    public FormMetaDTO getNCDFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.NCD, Constants.HOUSEHOLD_MEMBER_REGISTER);
    }

    /**
     * It provides end point to get the form data of the rmnch clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/rmnch-formdata")
    public FormMetaDTO getRMNCHFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.RMNCH, Constants.HOUSEHOLD_MEMBER_REGISTER);
    }

    /**
     * It provides end point to get the form data of the tb clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/tb-formdata")
    public FormMetaDTO getTBFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.TB, Constants.HOUSEHOLD_MEMBER_REGISTER);
    }

    /**
     * It provides end point to get the form data of the household register's form type by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/household-formdata")
    public FormMetaDTO getHouseholdRegisterFormData() {
        return staticDataService.getFormDataByFormType(Constants.HOUSEHOLD_REGISTER);
    }

    /**
     * It provides end point to get the form data of the general screening's form type by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/general-screening-formdata")
    public FormMetaDTO getGeneralScreeningFormData() {
        return staticDataService.getFormDataByFormType(Constants.GENERAL_SCREENING);
    }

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
     * @return SuccessResponse<List<FormMetaDTO>> Response of the end point.
     */
    @PostMapping("/form-data")
    public SuccessResponse<List<FormMetaDTO>> getFormData(@RequestBody SearchRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getWorkflowFormDataForStaticData(request.getWorkflowNames()), HttpStatus.OK);
    }

    /**
     * It provides end point to get the meta data of workflow.
     *
     * @return SuccessResponse<List<FormMetaDTO>> Response of the end point.
     */
    @PostMapping("/meta-data")
    public SuccessResponse<StaticMetaDataResponseDTO> getMetaData(@RequestBody SearchRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA,
                staticDataService.getMetadata(request.getMetaNames(), null), HttpStatus.OK);
    }
    
    /**
     * It provides end point to get the static meta data for both above and under 5Y patients.
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/iccm-abovefive")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaData() {
        List<String> metaNames = List.of(Constants.SYSTEMIC_EXAMINATION, Constants.DIAGNOSIS, Constants.PRESENTING_COMPLAINTS,
                Constants.MEDICAL_SUPPLIES, Constants.COST, Constants.PATIENT_STATUS);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.AGE_ABOVE_5Y),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for both above and under 5Y patients.
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/iccm-under-two-months")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForICCMUnderTwoMonths() {
        List<String> metaNames = List.of(Constants.EXAMINATION, Constants.DIAGNOSIS, Constants.PATIENT_STATUS,
                Constants.COUNSELLED_ON);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.AGE_UNDER_2M),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static meta data for both above and under 5Y patients.
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/iccm-under-five-years")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForICCMUnderFiveYears() {
        List<String> metaNames = List.of(Constants.EXAMINATION, Constants.SYSTEMIC_EXAMINATION, Constants.SYMPTOMS_BY_CATEGORY);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.AGE_UNDER_5Y),
                HttpStatus.OK);
    }
    
    /**
     * It provides end point to get the static meta data for mother and neonate ANC .
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-neonate-anc")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherNeonateANC() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.OBSTETRIC_EXAMINATION,
                Constants.PREGNANCY_HISTORY, Constants.PATIENT_STATUS, Constants.BLOOD_GROUP);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.ANC),
                HttpStatus.OK);
    }
    
    /**
     * It provides end point to get the static meta data for mother and neonate PNC Mother.
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-neonate-pnc-mother")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherNeonatePNCMother() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.SYSTEMIC_EXAMINATION);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.PNC_MOTHER),
                HttpStatus.OK);
    }
    
    /**
     * It provides end point to get the static meta data for mother and neonate PNC Baby.
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-neonate-pnc-baby")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherNeonatePNCBaby() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.SYSTEMIC_EXAMINATION);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.PNC_BABY),
                HttpStatus.OK);
    }

    /**
     * It provides end point to get the static metadata for mother delivery.
     *
     * @return SuccessResponse<List<StaticMetaDataResponseDTO>> Response of the end point.
     */
    @PostMapping("/meta-data/mother-delivery")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForMotherDelivery() {
        List<String> metaNames = List.of(Constants.DELIVERY_AT, Constants.DELIVERY_BY, Constants.DELIVERY_TYPE,
                Constants.DELIVERY_STATUS, Constants.NEONATE_OUTCOME, Constants.RISK_FACTORS,
                Constants.CONDITION_OF_MOTHER, Constants.NEONATE_OUTCOME, Constants.MOTHER_DELIVERY_STATUS,
                Constants.SYMPTOMS_BY_CATEGORY, Constants.SYMPTOMS_BY_CATEGORY);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMetadata(metaNames,
                Constants.LABOUR_DELIVERY),
                HttpStatus.OK);
    }
    
}
