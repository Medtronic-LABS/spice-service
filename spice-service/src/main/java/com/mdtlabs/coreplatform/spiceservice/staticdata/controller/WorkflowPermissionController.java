package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.commonservice.common.MessageValidator;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowBuilderFeature;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowPermissionService;

/**
 * UHIS-3824 (WB1-B6): the signed-in user's Workflow Builder permission keys, so the portal can hide what they cannot
 * use. {@code entity.enabled} carries {@code config.version.enabled}; while it is off the list is empty and the
 * portal keeps its pre-builder screens.
 */
@RestController
public class WorkflowPermissionController {

    private final WorkflowPermissionService service;
    private final WorkflowBuilderFeature feature;

    public WorkflowPermissionController(WorkflowPermissionService service, WorkflowBuilderFeature feature) {
        this.service = service;
        this.feature = feature;
    }

    @GetMapping("/workflow-builder/permissions")
    public SuccessResponse<String> permissions() {
        boolean enabled = feature.isEnabled();
        List<String> keys = enabled ? new ArrayList<>(service.keys()) : List.of();
        String message = MessageValidator.getInstance().getMessage(Integer.toString(SuccessCode.GET_META_DATA.getKey()),
                Constants.SUCCESS_RESPONSE);
        return new SuccessResponse<>(message, Map.of("enabled", enabled), keys, HttpStatus.OK, (long) keys.size());
    }
}
