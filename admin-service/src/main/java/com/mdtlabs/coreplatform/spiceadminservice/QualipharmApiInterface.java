package com.mdtlabs.coreplatform.spiceadminservice;

import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

/**
 * This interface is used to access Qualipharm service APIs.
 *
 * @author Nandhakumar Karthikeyan
 */
@FeignClient(name = "Qualipharm-service", url = "https://q-api.healthstrat.co.ke/v1")
public interface QualipharmApiInterface {

    @PostMapping("/products/create")
    public Map<String, Object> createProduct(@RequestHeader("Authorization") String authToken,
                                             @RequestBody Map<String, String> product) throws FeignException;

    @PostMapping("/auth/login")
    public Map<String, Object> loginQualipharm(@RequestBody Map<String, String> userDetails) throws BadRequestException;

}
