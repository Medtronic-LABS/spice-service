package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.*;

/**
 * <p>
 * This an interface class for static data module you can implemented this class in any
 * class.
 * </p>
 */
public interface StaticDataService {


    /**
     * Getting form data based on the workflow and form type, after getting form meta performing business logics.
     *
     * @param formType form type as a string used to identify the form meta.
     * @return FormMetaDTO object.
     */
    FormMetaDTO getFormDataByFormType(String formType);

    /**
     * Getting form data based on the workflow and form type, after getting form meta performing business logics.
     *
     * @param workflowName workflow name as a string used to identify the form meta.
     * @param formType     form type as a string used to identify the form meta.
     * @return FormMetaDTO object.
     */
    FormMetaDTO getFormDataByFormTypeAndWorkflow(String workflowName, String formType);

    /**
     * Gets a user data like villages and healthfacility and user profile.
     *
     * @return StaticUserDataResponseDTO
     */
    StaticUserDataResponseDTO getUserStaticData();

    /**
     * Gets form datas based on workflows.
     *
     * @param workflowIds
     * @return List<FormMetaDTO>
     */
    MetaDTO getWorkflowFormDataForStaticData(List<Long> workflowIds);

    /**
     * Gets a meta data based in names.
     *
     * @param metaNames meta names
     * @param type      type of the review
     * @return StaticMetaDataResponseDTO
     */
    StaticMetaDataResponseDTO getMetadata(List<String> metaNames, String type);

    /**
     * Fetches all mobile users and health facilities.
     *
     * @return StaticUserDataResponseDTO - This return object contains the list of all mobile users and health facilities.
     */
    StaticUserDataResponseDTO getMobileUsersAndFacilities();

    /**
     * to get all diagnosis information.
     *
     * @return list
     */
    List<DiseaseCategoryDTO> getAllDiagnosis();
}
