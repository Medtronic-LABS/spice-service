package com.mdtlabs.coreplatform.spiceservice.apiinterface;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.OfflineSyncLogDTO;
import com.mdtlabs.coreplatform.spiceservice.FeignConfig;


/**
 * Feign client interface for interacting with the offline-service.
 * <p>
 * This interface defines the API calls that can be made to the offline-service. It uses Feign, a declarative web service client,
 * to simplify calling RESTful web services. The {@code @FeignClient} annotation specifies the name of the microservice
 * and the base URL for the service calls. Methods within this interface are mapped to specific service endpoints.
 * </p>
 */
@FeignClient(name = "offline-service", url = "${app.offline-service}", configuration = FeignConfig.class)
public interface OfflineApiInterface {

    /**
     * Handles HTTP POST requests to save an offline sync log.
     *
     * @param offlineSyncLogDTO The DTO containing offline sync log details.
     * @return {@code true} if the log was saved successfully, {@code false} otherwise.
     */
    @PostMapping("/offline-sync/save")
    public Boolean saveOfflineSyncLog(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                    @RequestHeader(Constants.HEADER_CLIENT) String client, @RequestBody OfflineSyncLogDTO offlineSyncLogDTO);
}
