package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuAdminDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuUpdateDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.MenuAdminService;

import jakarta.validation.Valid;

/**
 * UHIS-3210: admin API for the main-tab menu of a role. Access is granted per role through {@code api_role_permission}.
 */
@RestController
@RequestMapping("/menu")
@Validated
public class MenuController {

    private final MenuAdminService menuAdminService;

    public MenuController(MenuAdminService menuAdminService) {
        this.menuAdminService = menuAdminService;
    }

    /** Creates or replaces the menu of {@code roleName} for the country (null = all) and app type. Items not listed are off. */
    @PutMapping
    public SuccessResponse<MenuAdminDTO> upsert(@RequestBody @Valid MenuUpdateDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_MENU, menuAdminService.upsert(request), HttpStatus.OK);
    }

    @GetMapping("/{role}")
    public SuccessResponse<MenuAdminDTO> get(@PathVariable("role") String role,
                                             @RequestParam(value = "countryId", required = false) Long countryId,
                                             @RequestParam("appType") String appType) {
        return new SuccessResponse<>(SuccessCode.GET_MENU, menuAdminService.get(role, countryId, appType), HttpStatus.OK);
    }
}
