package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;


/**
 * This interface class for user-service api calls.
 * 
 */
@FeignClient(name = "user-service", url = "${app.user-service}")
public interface UserServiceApiInterface {

    /**
     * Gets villages for user.
     * 
     * @param authorization
     * @param client
     * @param userId
     * @return ResponseEntity<List<VillageDTO>>
     */ 
    @PostMapping("/user/user-villages/{userId}")
    public ResponseEntity<UserResponseDTO> getUserVillages(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                           @RequestHeader(Constants.HEADER_CLIENT) String client, @PathVariable("userId") Long userId);

    @PostMapping("/user/mobile-users")
    List<UserResponseDTO> getAllMobileUsers(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                            @RequestHeader(Constants.CLIENT) String client);

}
