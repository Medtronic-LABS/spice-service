package com.mdtlabs.coreplatform.spiceservice.metadata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;

/**
 * This interface is responsible for performing database operations between
 * server and FormMeta entity.
 *
 */
@Repository
public interface FormMetaRepository extends JpaRepository<FormMeta, Long> {

	// Get query for form meta based on form type
	static final String GET_QUERY_FOR_FORM_META_BY_TYPE = "FROM FormMeta AS form left join form.clinicalWorkflow as workflow  WHERE "
			+ " form.isDeleted = false AND form.isActive = true ";

	// Get query for form meta based on form type and clinical workflow
	static final String GET_QUERY_FOR_FORM_META_BY_TYPE_AND_CLINICAL_WORKFLOW = GET_QUERY_FOR_FORM_META_BY_TYPE
			+ " AND form.clinicalWorkflow.workflowName = (:workflowName) OR form.formType = (:formType)";

	// Get query for form meta based on form type and clinical workflow
	static final String GET_QUERY_FOR_FORM_META_BY_CLINICAL_WORKFLOW = GET_QUERY_FOR_FORM_META_BY_TYPE
			+ " AND workflow.workflowName in (:workflowNames) OR form.formType in (:formTypes)";


	/**
	 * Get query for form meta based on form type
	 *
	 * @param formType formType is the type of string used to retrieve the form meta.
	 * @return FormMeta object.
	 */
	@Query(value = GET_QUERY_FOR_FORM_META_BY_TYPE)
	FormMeta getFormMetaByFormType(String formType);

	/**
	 * Get query for form meta based on form type
	 *
	 * @param workflowName workflowName is the type of string used to retrieve the form meta.
	 * @param formType formType is the type of string used to retrieve the form meta.
	 * @return FormMeta object.
	 */
	@Query(value = GET_QUERY_FOR_FORM_META_BY_TYPE_AND_CLINICAL_WORKFLOW)
	FormMeta getFormMetaByFormTypeAndClinicalWorkflowName(String workflowName, String formType);

	/**
	 * Get query for form meta based on clinicalworkflow ids and form types.
	 * 
	 * @param ids
	 * @param formTypes
	 * @return List<FormMeta>
	 */
	@Query(value = GET_QUERY_FOR_FORM_META_BY_CLINICAL_WORKFLOW)
	List<FormMeta> getFormMetaByClinicalWorkflowIds(@Param("workflowNames") List<String> workflowNames, @Param("formTypes") List<String> formTypes);

}
