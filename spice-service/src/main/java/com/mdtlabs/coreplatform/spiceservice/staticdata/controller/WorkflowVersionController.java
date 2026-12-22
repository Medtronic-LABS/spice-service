package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDetailsDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDraftDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowFormDraftRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowVersionDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowBuilderFeature;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowVersionService;

/**
 * UHIS-3819 (WB1-B1): draft, publish, history and rollback of a workflow in the Workflow Builder. {@code key} is the
 * builder's workflow key (for example {@code anc}, {@code pw-registration}). 404 while {@code config.version.enabled}
 * is off.
 */
@RestController
@RequestMapping("/workflow-builder/workflows/{key}")
public class WorkflowVersionController {

    private final WorkflowVersionService service;
    private final WorkflowBuilderFeature feature;

    public WorkflowVersionController(WorkflowVersionService service, WorkflowBuilderFeature feature) {
        this.service = service;
        this.feature = feature;
    }

    /** The working copy of each form, the live version, and what the draft changes. */
    @GetMapping("/draft")
    public SuccessResponse<WorkflowDraftDTO> draft(@PathVariable("key") String key) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.draft(key), HttpStatus.OK);
    }

    /** Saves one form into the draft. Body: {@code {"formInput": "...", "baseVersion": 3, "draftHash": "..."}}. */
    @PutMapping("/forms/{formType}/draft")
    public SuccessResponse<WorkflowDraftDTO> saveFormDraft(@PathVariable("key") String key,
                                                           @PathVariable("formType") String formType,
                                                           @RequestBody WorkflowFormDraftRequestDTO request) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.saveFormDraft(key, formType, request), HttpStatus.OK);
    }

    /**
     * UHIS-3821: saves the workflow's details (display name) into the draft. Body:
     * {@code {"displayName": {"en": "Antenatal care", "bn": "..."}, "baseVersion": 3}}.
     */
    @PutMapping("/details/draft")
    public SuccessResponse<WorkflowDraftDTO> saveDetailsDraft(@PathVariable("key") String key,
                                                              @RequestBody WorkflowDetailsDraftRequestDTO request) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.saveDetailsDraft(key, request), HttpStatus.OK);
    }

    /** Discards the whole draft; the live version stays. */
    @DeleteMapping("/draft")
    public SuccessResponse<WorkflowDraftDTO> discardDraft(@PathVariable("key") String key) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.discardDraft(key), HttpStatus.OK);
    }

    /** Publishes the draft as the next version. Optional body: {@code {"baseVersion": 3}}. */
    @PostMapping("/publish")
    public SuccessResponse<WorkflowVersionDTO> publish(@PathVariable("key") String key,
                                                       @RequestBody(required = false) Map<String, Integer> body) {
        feature.requireEnabled();
        Integer baseVersion = Objects.isNull(body) ? null : body.get("baseVersion");
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.publish(key, baseVersion), HttpStatus.OK);
    }

    /** History, newest first. */
    @GetMapping("/versions")
    public SuccessResponse<WorkflowVersionDTO> versions(@PathVariable("key") String key) {
        feature.requireEnabled();
        List<WorkflowVersionDTO> versions = service.versions(key);
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, versions, (long) versions.size(), HttpStatus.OK);
    }

    /** Copies an older version into a new draft, to be published. */
    @PostMapping("/versions/{version}/restore")
    public SuccessResponse<WorkflowDraftDTO> restore(@PathVariable("key") String key, @PathVariable("version") int version) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.restore(key, version), HttpStatus.OK);
    }
}
