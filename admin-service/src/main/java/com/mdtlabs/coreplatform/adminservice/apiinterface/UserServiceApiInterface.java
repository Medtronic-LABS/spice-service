package com.mdtlabs.coreplatform.adminservice.apiinterface;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;

@FeignClient(name = "user-service", url = "${app.user-service}")
public interface UserServiceApiInterface {


    @PostMapping("/organization/add-user")
    public ResponseEntity<UserResponseDTO> addAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
       @RequestHeader(Constants.CLIENT) String client, @RequestBody UserRequestDTO request);

    @PostMapping("/organization/update-user")
    public ResponseEntity<UserResponseDTO> updateAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.CLIENT) String client, @RequestBody UserRequestDTO request);

    @PostMapping("/organization/remove-user")
    public ResponseEntity<UserResponseDTO> removeAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.CLIENT) String client, @RequestBody SearchRequestDTO request);

    @PostMapping("/user/tenant-peer-supervisors")
    public ResponseEntity<List<UserResponseDTO>> getPeerSupervisors(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.CLIENT) String client, @RequestBody SearchRequestDTO request);

    @PostMapping("/organization/update-healthfacility")
    public ResponseEntity<Boolean> udpateHealthFacilityOrganization(@RequestHeader(Constants.AUTHORIZATION) String authorization, 
        @RequestHeader(Constants.CLIENT) String client, @RequestBody HealthFacilityRequestDTO request);


    
    
}
