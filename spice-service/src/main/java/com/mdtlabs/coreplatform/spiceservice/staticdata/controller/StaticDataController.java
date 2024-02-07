package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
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
    @PostMapping("/form_data/workflow/cbs")
    public FormMetaDTO getCBSFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.CBS, Constants.HOUSEHOLD_VISIT);
    }

    /**
     * It provides end point to get the form data of the iccm clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/form_data/workflow/iccm")
    public FormMetaDTO getICCMFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.ICCM, Constants.HOUSEHOLD_VISIT);
    }

    /**
     * It provides end point to get the form data of the ncd clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/form_data/workflow/ncd")
    public FormMetaDTO getNCDFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.NCD, Constants.HOUSEHOLD_VISIT);
    }

    /**
     * It provides end point to get the form data of the rmnch clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/form_data/workflow/rmnch")
    public FormMetaDTO getRMNCHFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.RMNCH, Constants.HOUSEHOLD_VISIT);
    }

    /**
     * It provides end point to get the form data of the tb clinical workflow by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/form_data/workflow/tb")
    public FormMetaDTO getTBFormData() {
        return staticDataService.getFormDataByFormTypeAndWorkflow(Constants.TB, Constants.HOUSEHOLD_VISIT);
    }

    /**
     * It provides end point to get the form data of the household register's form type by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/form_data/type/household_register")
    public FormMetaDTO getHouseholdRegisterFormData() {
        return staticDataService.getFormDataByFormType(Constants.HOUSEHOLD_REGISTER);
    }

    /**
     * It provides end point to get the form data of the general screening's form type by interacting with
     * StaticDataService.
     *
     * @return FormMetaDTO Response of the end point.
     */
    @PostMapping("/form_data/type/general_screening")
    public FormMetaDTO getGeneralScreeningFormData() {
        return staticDataService.getFormDataByFormType(Constants.GENERAL_SCREENING);
    }
}
