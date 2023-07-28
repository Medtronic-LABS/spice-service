package com.mdtlabs.coreplatform.spiceservice;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.model.dto.spice.QualipharmPrescriptionDTO;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * This interface is used to access Qualipharm service APIs.
 *
 * @author Nandhakumar Karthikeyan
 */
@FeignClient(name = "Qualipharm-service", url = "https://q-api.healthstrat.co.ke/v1")
public interface QualipharmApiInterface {

    @GetMapping("/products?ProductNumber={product_number}")
    public List<Map<String, Object>> getProduct(@RequestHeader("Authorization") String authToken,
                                                @PathVariable("product_number") String productNumber) throws FeignException;

    @PostMapping("/auth/login")
    public Map<String, Object> loginQualipharm(@RequestBody Map<String, String> userDetails) throws BadRequestException;

    @PostMapping("/prescriptions")
    public Map<String, String> createPrescription(@RequestHeader("Authorization") String authToken,
                                                  @RequestBody QualipharmPrescriptionDTO prescriptionData) throws FeignException;

}
