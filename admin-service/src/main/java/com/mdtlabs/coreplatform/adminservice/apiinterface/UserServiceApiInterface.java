package com.mdtlabs.coreplatform.adminservice.apiinterface;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

@FeignClient(name = "user-service", url = "${app.user-service}")
public interface UserServiceApiInterface {

    // @PostMapping("/organization/validate/{org-name}")
    // public ResponseEntity<Boolean> validateOrganization(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
    //     @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @PathVariable("org-name") String orgName);

    // @PostMapping("/user/validate-users")
    // public ResponseEntity<Boolean> validateUsers(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
    //     @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @RequestBody List<UserRequestDTO> users);

    // @PostMapping("/user/create")
    // public ResponseEntity<Boolean> createUsers(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
    //     @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @RequestBody List<User> users);

    // @PostMapping("/organization/create")
    // public ResponseEntity<Organization> createOrganization(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
    //     @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @RequestBody Organization organization);

    @PostMapping("/organization/add-user")
    public ResponseEntity<UserResponseDTO> addAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @RequestBody UserRequestDTO request);

    @PostMapping("/organization/update-user")
    public ResponseEntity<UserResponseDTO> updateAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @RequestBody UserRequestDTO request);

    @PostMapping("/organization/remove-user")
    public ResponseEntity<UserResponseDTO> removeAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.HEADER_TENANT_ID) Long tenantId, @RequestBody SearchRequestDTO request);


    
    
}
