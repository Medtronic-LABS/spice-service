package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.service.ClinicalWorkflowService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ClinicalWorkflow;

/**
 * <p>
 * The ClinicalWorkflowController class is a REST controller that handles requests related to ClinicalWorkflow.
 * </p>
 *
 * @author Karthick M
 */
@RestController
@RequestMapping("/clinical-workflow")
public class ClinicalWorkflowController {
    
    @Autowired
    private ClinicalWorkflowService workflowService;
    
    /**
     * <p>
     *   This method is used to add an account workflow data.
     * </p>
     *
     * @param workflowDto {@link ClinicalWorkflow} Workflow entity
     * @return {@link SuccessResponse Workflow} Workflow entity
     */
    @PostMapping("/create")
    public SuccessResponse<ClinicalWorkflow> addWorkflow(@RequestBody ClinicalWorkflow workflow) {
        return new SuccessResponse<>(SuccessCode.WORKFLOW_SAVE, HttpStatus.CREATED,
            workflowService.createWorkflow(workflow).getName());
    }

    /**
     * <p>
     *   This method is used to retrieve account workflow details with the condition.
     * </p>
     *
     * @param searchRequestDto {@link SearchRequestDTO} Search request dto
     * @return {@link SuccessResponse Workflow} Account workflow entity
     */
    @PostMapping("/list")
    public SuccessResponse<ClinicalWorkflow> getWorkflows(@RequestBody SearchRequestDTO searchRequestDto) {
        ResponseListDTO<ClinicalWorkflow> accountWorkFlowDetails = workflowService
            .getWorkflows(searchRequestDto);
        return new SuccessResponse<>(SuccessCode.GET_WORKFLOW, accountWorkFlowDetails.getData(), 
            accountWorkFlowDetails.getTotalCount(), HttpStatus.OK);
    }

    /**
     * <p>
     *   Used to update an account workflow view screens.
     * </p>
     *
     * @param workflowDto {@link ClinicalWorkflow} Account workflow
     * @return {@link SuccessResponse Workflow} Account workflow Entity
     */
    @PutMapping("/update")
    public SuccessResponse<ClinicalWorkflow> updateWorkflow(@RequestBody ClinicalWorkflow workflow) {
        return new SuccessResponse<>(SuccessCode.WORKFLOW_UPDATE, HttpStatus.OK,
            workflowService.updateWorkflow(workflow).getName());
    }
	
    /**
     * <p>
     *   Used to delete an account workflow by its id.
     * </p>
     *
     * @param id Workflow id
     * @return {@link SuccessResponse Workflow} Workflow entity
     */
    @PutMapping("/remove")
    public SuccessResponse<ClinicalWorkflow> deleteWorkflowById(@RequestBody SearchRequestDTO request) {
        workflowService.removeWorkflowById(request.getId());
        return new SuccessResponse<>(SuccessCode.WORKFLOW_DELETE, HttpStatus.OK);
    }

    /**
     * <p>
     *   Gets all workflows.
     * </p>
     *
     * @return {@link List} List of Workflows
     */
    @PostMapping("/get-all-workflows")
    public List<ClinicalWorkflow> getAllWorkFlows() {
        return workflowService.getAllWorkflows();
    }

    /**
     * <p>
     *   Gets all workflows.
     * </p>
     *
     * @return {@link List} List of Workflows
     */
    @PostMapping("/get-workflows")
    public List<ClinicalWorkflow> getAllWorkFlowsByIds(@RequestBody List<Long> ids) {
        return workflowService.getWorkflowsByIds(ids);
    }
}
