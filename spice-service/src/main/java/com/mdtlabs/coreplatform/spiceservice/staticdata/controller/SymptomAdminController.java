package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomValueDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.SymptomAdminService;

/**
 * UHIS-3249: admin API for a symptom's per-language label and order. SUPER_ADMIN or a super user, checked in code.
 */
@RestController
@RequestMapping("/symptom-values")
public class SymptomAdminController {

    private final SymptomAdminService service;

    public SymptomAdminController(SymptomAdminService service) {
        this.service = service;
    }

    @GetMapping("/types")
    public SuccessResponse<MetaCategoryDTO> types() {
        List<MetaCategoryDTO> types = service.types();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, types, (long) types.size(), HttpStatus.OK);
    }

    @GetMapping
    public SuccessResponse<SymptomValueDTO> values(@RequestParam("type") String type) {
        List<SymptomValueDTO> values = service.values(type);
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, values, (long) values.size(), HttpStatus.OK);
    }

    @PutMapping("/{id}")
    public SuccessResponse<SymptomValueDTO> update(@PathVariable("id") Long id, @RequestBody SymptomEditDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.update(id, request), HttpStatus.OK);
    }
}
