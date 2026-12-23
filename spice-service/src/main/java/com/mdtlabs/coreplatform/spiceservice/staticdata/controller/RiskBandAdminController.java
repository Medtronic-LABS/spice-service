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

import com.mdtlabs.coreplatform.spiceservice.common.dto.RiskBandEditDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.RiskBandService;

/**
 * UHIS-3413: admin API to read and save the risk thresholds. SUPER_ADMIN or a super user, checked in code. An approval
 * step for risk changes is not decided yet; until it is, a save takes effect at once.
 */
@RestController
@RequestMapping("/risk-bands")
public class RiskBandAdminController {

    private final RiskBandService service;

    public RiskBandAdminController(RiskBandService service) {
        this.service = service;
    }

    @GetMapping
    public SuccessResponse<Map<String, Object>> list() {
        List<Map<String, Object>> bands = service.list();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, bands, (long) bands.size(), HttpStatus.OK);
    }

    @PutMapping("/{domain}")
    public SuccessResponse<Map<String, Object>> update(@PathVariable("domain") String domain,
                                                       @RequestBody RiskBandEditDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA,
                service.update(domain, Objects.isNull(request) ? null : request.getThresholds()), HttpStatus.OK);
    }
}
