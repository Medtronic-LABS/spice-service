package com.mdtlabs.coreplatform.spiceservice.offlinelog.controller;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.spice.OfflineLog;
import com.mdtlabs.coreplatform.spiceservice.offlinelog.service.OfflineLogService;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

/**
 * <p>
 *  OfflineLogControllerTest class used to test all possible positive
 *  and negative cases for all methods and conditions used in OfflineLogController class.
 * </p>
 *
 * @author Nandhakumar created on Jun 07, 2023
 */
@ExtendWith(MockitoExtension.class)
class OfflineLogControllerTest {

    @InjectMocks
    OfflineLogController offlineLogController;

    @Mock
    OfflineLogService offlineLogService;

    @Test
    void createOfflineLog() {
        OfflineLog offlineLog = TestDataProvider.getOfflineLog();
        offlineLog.setId(1l);
        when(offlineLogService.createOfflineLog(offlineLog)).thenReturn(offlineLog);
        OfflineLog response = offlineLogController.createOfflineLog(offlineLog);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(Constants.ONE, offlineLog.getId());
    }
}