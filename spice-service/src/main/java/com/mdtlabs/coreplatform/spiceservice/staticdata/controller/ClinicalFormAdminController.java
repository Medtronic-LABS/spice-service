package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.ClinicalFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ClinicalFormEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowCatalogRowDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.ClinicalFormAdminService;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowPermissionService;

/**
 * UHIS-3402: admin API to list, read and save the clinical forms. SUPER_ADMIN or a super user, checked in code.
 */
@RestController
@RequestMapping("/clinical-forms")
public class ClinicalFormAdminController {

    private final ClinicalFormAdminService service;
    private final WorkflowPermissionService permissions;

    public ClinicalFormAdminController(ClinicalFormAdminService service, WorkflowPermissionService permissions) {
        this.service = service;
        this.permissions = permissions;
    }

    @GetMapping
    public SuccessResponse<ClinicalFormDTO> list() {
        List<ClinicalFormDTO> forms = service.list();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, forms, (long) forms.size(), HttpStatus.OK);
    }

    /**
     * The Workflows screen's rows (WorkflowCatalog): key, name, forms and what health workers see. Only for users with
     * the builder's view permission (Program Administrator, super user). Checked here as well as in
     * api_role_permission, because GET /clinical-forms/{formType} (SUPER_ADMIN) also matches this path.
     */
    @GetMapping("/workflows")
    public SuccessResponse<WorkflowCatalogRowDTO> workflows() {
        permissions.require(WorkflowPermissionService.VIEW);
        List<WorkflowCatalogRowDTO> rows = service.workflows().stream()
                .map(e -> new WorkflowCatalogRowDTO(e.key(), e.name(), e.formTypes(), e.shownAs(), e.viewOnlyForms(),
                        e.viewOnlySections(), WorkflowCatalogRowDTO.tabsOf(e.visitTabs()), e.appRules(),
                        e.appInputs())).toList();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, rows, (long) rows.size(), HttpStatus.OK);
    }

    @GetMapping("/{formType}")
    public SuccessResponse<ClinicalFormDTO> get(@PathVariable("formType") String formType) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.get(formType), HttpStatus.OK);
    }

    @PutMapping("/{formType}")
    public SuccessResponse<ClinicalFormDTO> update(@PathVariable("formType") String formType,
                                                   @RequestBody ClinicalFormEditDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.update(formType, request), HttpStatus.OK);
    }
}
