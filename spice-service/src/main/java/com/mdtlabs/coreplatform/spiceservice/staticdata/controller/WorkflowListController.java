package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowBuilderFeature;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowVersionService;

/** UHIS-3828 (WB1-B10): the Workflow Builder's list of workflows. 404 while the builder is switched off. */
@RestController
public class WorkflowListController {

    private final WorkflowVersionService service;
    private final WorkflowBuilderFeature feature;

    public WorkflowListController(WorkflowVersionService service, WorkflowBuilderFeature feature) {
        this.service = service;
        this.feature = feature;
    }

    @GetMapping("/workflow-builder/workflows")
    public SuccessResponse<WorkflowSummaryDTO> workflows() {
        feature.requireEnabled();
        List<WorkflowSummaryDTO> rows = service.list();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, rows, (long) rows.size(), HttpStatus.OK);
    }
}
