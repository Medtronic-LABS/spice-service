package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;

public interface ClinicalWorkflowService {
    
    /**
	 * <p>
	 *   This method is used to add a new account workflow.
	 * </p>
	 *
	 * @param ClinicalWorkflow {@link ClinicalWorkflow} workflow entity
	 * @return {@link ClinicalWorkflow} Workflow entity
	 */
	public ClinicalWorkflow createWorkflow(ClinicalWorkflow workflow);

	/**
	 * <p>
	 *   This method is used to get the account workflow details based on country id
	 *   and name.
	 * </p>
	 *
	 * @param searchRequestDto {@link SearchRequestDTO} Search request dto
	 * @return {@link Map} List of Workflow entity
	 */
	public ResponseListDTO<ClinicalWorkflow> getWorkflows(SearchRequestDTO searchRequestDto);

	/**
	 * <p>
	 *   This method is used to update the account workflow such as view screen.
	 * </p>
	 *
	 * @param ClinicalWorkflow {@link ClinicalWorkflow} workflow entity
	 * @return {@link ClinicalWorkflow} Workflow entity
	 */
	public ClinicalWorkflow updateWorkflow(ClinicalWorkflow workflow);

	/**
	 * <p>
	 *   This method is used to delete the account workflow by updating isDeleted
	 *   column status.
	 * </p>
	 *
	 * @param id Workflow id
	 * @return boolean True or false
	 */
	public boolean removeWorkflowById(long id);

	/**
	 * <p>
	 *   This method is used to get list of account work flows.
	 * </p>
	 *
	 * @return {@link List} Account workflow list
	 */
	public List<ClinicalWorkflow> getAllWorkflows();

	/**
     * <p>
     *   Gets list of account workflows based on workflow Ids.
     * </p>
	 *
	 * @param workflowIds {@link List} List of workflow Ids.
     * @return {@link List} List of Workflow entity
     */
	public List<ClinicalWorkflow> getWorkflowsByIds(List<Long> workflowIds);
	
}
