package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ContextsDTO;

import feign.FeignException;

@FeignClient(name = "auth-service", url = "${auth-service}")
public interface AuthServiceApiInterface {
    
    @PostMapping("/authenticate")
    public ContextsDTO validateToken(@RequestHeader("Authorization") String token, @RequestHeader("client") String client) throws FeignException;
}
