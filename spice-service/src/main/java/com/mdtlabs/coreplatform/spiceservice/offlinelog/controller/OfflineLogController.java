package com.mdtlabs.coreplatform.spiceservice.offlinelog.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;
import com.mdtlabs.coreplatform.spiceservice.offlinelog.service.OfflineLogService;

/**
 * This is the conntroller class for the offlineLog entity. It maintains the
 * request and response for the offlineLog Entity.
 *
 * @author Nandhakumar K created on Jul 3, 2023
 */
@RestController
@RequestMapping(value = "/offline")
public class OfflineLogController {

    @Autowired
    private OfflineLogService offlineLogService;

    /**
     * This method is used to create offlinelog.
     *
     * @param OfflineLog - OfflineLog 
     * @return OfflineLog Entity.
     */
    @PostMapping(value = "/create")
	public OfflineLog createOfflineLog(@RequestBody OfflineLog offlineLog) {
        return offlineLogService.createOfflineLog(offlineLog);
	}
    
}
