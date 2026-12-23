package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.FeignConfig;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CfrServiceResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardCountDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.TeleSupportDashboardRequestDTO;

/**
 * Feign client for cfr-service, the reporting service that reads the report database.
 */
@FeignClient(name = "cfr-service", url = "${app.cfr-service}", configuration = FeignConfig.class)
public interface CfrServiceApiInterface {

    /**
     * Gets the Tele Support dashboard counts of the authenticated user for the given period (UHIS-3838).
     *
     * @param token    the caller's authorization token
     * @param client   the caller's client type
     * @param tenantId the caller's tenant
     * @param request  the period as {@code yyyy-MM-dd} Bangladesh calendar days
     * @return the counts wrapped in cfr-service's response envelope
     */
    @PostMapping("/tele-support/dashboard-count")
    CfrServiceResponseDTO<TeleSupportDashboardCountDTO> getTeleSupportDashboardCount(
            @RequestHeader(Constants.AUTHORIZATION) String token,
            @RequestHeader(Constants.HEADER_CLIENT) String client,
            @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId,
            @RequestBody TeleSupportDashboardRequestDTO request);
}
