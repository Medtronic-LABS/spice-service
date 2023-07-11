package com.mdtlabs.coreplatform.spiceservice.offlinelog.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;

public interface OfflineLogService {
   
    /**
     * Create Patinet offline log
     *
     * @param OfflineLog - OfflineLog entity
     * @return OfflineLog - entity
     * @throws JsonProcessingException
     * @throws JsonMappingException
     */
    public OfflineLog createOfflineLog(OfflineLog offlineLog);
}
