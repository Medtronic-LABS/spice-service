package com.mdtlabs.coreplatform.adminservice.Village.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import com.mdtlabs.coreplatform.adminservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.adminservice.controller.VillageController;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.service.VillageService;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

/**
 * <p>
 * The VillageControllerTest class is a JUnit test class that tests the functionality of the
 * VillageController class.
 * </p>
 * 
 * @author Divya S
 */
@ExtendWith(MockitoExtension.class)
class VillageControllerTest {

    @Mock
    private VillageService villageService;

    @InjectMocks
    private VillageController villageController;

    @Test
    void uploadFileTest() {
        //given
        MultipartFile multipartFile = mock(MultipartFile.class);
        List<Village> villages = List.of(TestDataProvider.getVillage());

        //then
        SuccessResponse<List<Village>> actualResponse = villageController.uploadVillage(multipartFile);
        assertNotNull(actualResponse);
        assertEquals(HttpStatus.OK, actualResponse.getStatusCode());
    }

    @Test
    void downloadFileTest() {
        //then
        SuccessResponse<byte[]> actualResponse = villageController.downloadVillage();
        assertNotNull(actualResponse);
        assertEquals(HttpStatus.OK, actualResponse.getStatusCode());
    }
}