package com.mdtlabs.coreplatform.adminservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;

/**
 * <p>
 * The SubVillageControllerTest class is a JUnit test class that tests the functionality of the
 * SubVillageController class.
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 07, 2026
 */
@ExtendWith(MockitoExtension.class)
class SubVillageControllerTest {

    @Mock
    private SubVillageService subVillageService;

    @InjectMocks
    private SubVillageController subVillageController;

    @Test
    void getSubVillageDetailsTest() {
        //given
        Long subVillageId = 1L;
        SubVillageDTO subVillageDTO = new SubVillageDTO();
        subVillageDTO.setId(subVillageId);
        subVillageDTO.setName("Test Sub Village");
        subVillageDTO.setCode("V001");

        //when
        when(subVillageService.getSubVillageDetailsBySubVillageId(subVillageId)).thenReturn(subVillageDTO);

        //then
        SuccessResponse<SubVillageDTO> actualResponse = subVillageController.getSubVillageDetails(subVillageId);
        assertNotNull(actualResponse);
        assertEquals(HttpStatus.OK, actualResponse.getStatusCode());
    }

    @Test
    void getSubVillageDetailsNotFoundTest() {
        //given
        Long subVillageId = 999L;

        //when
        when(subVillageService.getSubVillageDetailsBySubVillageId(subVillageId)).thenReturn(null);

        //then
        SuccessResponse<SubVillageDTO> actualResponse = subVillageController.getSubVillageDetails(subVillageId);
        assertNotNull(actualResponse);
        assertEquals(HttpStatus.OK, actualResponse.getStatusCode());
    }
}

