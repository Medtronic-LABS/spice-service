package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowRulesDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowRulesEditDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowRulesAdminService;

/**
 * UHIS-3410: admin API to read and save the editable rules (visit gaps, care windows) of a workflow.
 * SUPER_ADMIN or a super user, checked in code.
 */
@RestController
@RequestMapping("/workflow-rules")
public class WorkflowRulesAdminController {

    private final WorkflowRulesAdminService service;

    public WorkflowRulesAdminController(WorkflowRulesAdminService service) {
        this.service = service;
    }

    @GetMapping
    public SuccessResponse<WorkflowRulesDTO> list() {
        List<WorkflowRulesDTO> rules = service.list();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, rules, (long) rules.size(), HttpStatus.OK);
    }

    @PutMapping("/{workflow}")
    public SuccessResponse<WorkflowRulesDTO> update(@PathVariable("workflow") String workflow,
                                                    @RequestBody WorkflowRulesEditDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.update(workflow, request), HttpStatus.OK);
    }
}
