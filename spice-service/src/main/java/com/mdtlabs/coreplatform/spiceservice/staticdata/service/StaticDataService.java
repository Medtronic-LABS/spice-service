package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;

/**
 * <p>
 * This an interface class for static data module you can implemented this class in any
 * class.
 * </p>
 *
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
     * @param formType form type as a string used to identify the form meta.
     * @return FormMetaDTO object.
     */
    FormMetaDTO getFormDataByFormTypeAndWorkflow(String workflowName, String formType);

}
