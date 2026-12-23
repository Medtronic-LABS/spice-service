package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaValueDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaValueRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.MetaValueAdminService;

import jakarta.validation.Valid;

/**
 * UHIS-3247: admin API for the list values in the {@code meta} table. SUPER_ADMIN or a super user, checked in code.
 */
@RestController
@RequestMapping("/meta-values")
@Validated
public class MetaValueController {

    private final MetaValueAdminService service;

    public MetaValueController(MetaValueAdminService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public SuccessResponse<MetaCategoryDTO> categories() {
        List<MetaCategoryDTO> categories = service.categories();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, categories, (long) categories.size(), HttpStatus.OK);
    }

    @GetMapping
    public SuccessResponse<MetaValueDTO> values(@RequestParam("category") String category) {
        List<MetaValueDTO> values = service.values(category);
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, values, (long) values.size(), HttpStatus.OK);
    }

    @PostMapping
    public SuccessResponse<MetaValueDTO> create(@RequestBody @Valid MetaValueRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.create(request), HttpStatus.OK);
    }

    @PutMapping("/{id}")
    public SuccessResponse<MetaValueDTO> update(@PathVariable("id") Long id, @RequestBody @Valid MetaValueRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.update(id, request), HttpStatus.OK);
    }
}
