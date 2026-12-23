package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CvdChartEditDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.CvdChartAdminService;

/**
 * UHIS-3415: admin API to read and save the CVD risk chart. SUPER_ADMIN or a super user, checked in code.
 */
@RestController
@RequestMapping("/cvd-chart")
public class CvdChartAdminController {

    private final CvdChartAdminService service;

    public CvdChartAdminController(CvdChartAdminService service) {
        this.service = service;
    }

    @GetMapping
    public SuccessResponse<Map<String, Object>> list() {
        List<Map<String, Object>> charts = service.list();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, charts, (long) charts.size(), HttpStatus.OK);
    }

    @PutMapping("/{id}")
    public SuccessResponse<Map<String, Object>> update(@PathVariable("id") Long id, @RequestBody CvdChartEditDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA,
                service.update(id, Objects.isNull(request) ? null : request.getChart()), HttpStatus.OK);
    }
}
