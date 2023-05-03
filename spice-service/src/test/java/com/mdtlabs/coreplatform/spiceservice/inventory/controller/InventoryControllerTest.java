package com.mdtlabs.coreplatform.spiceservice.inventory.controller;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.dto.spice.InventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationInventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.Inventory.controller.InventoryController;
import com.mdtlabs.coreplatform.spiceservice.Inventory.service.InventoryService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.ParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class InventoryControllerTest {
    @InjectMocks()
    private InventoryController inventoryController;
    @Mock
    private InventoryService inventoryService;
    private SuccessResponse<InventoryDTO> inventorySuccessResponse;
    private Map<String, String> inventoryResponse;

    @Test
    @DisplayName("Add new Inventory Controller")
    void addNewInventory() throws ParseException {
        //given
        InventoryDTO inventoryDTO = TestDataProvider.getInventoryDTO();
        List<InventoryDTO> inventoryDTOs = Arrays.asList(inventoryDTO);
        //when
        when(inventoryService.addNewInventory(inventoryDTOs)).thenReturn(Map.of(Constants.MESSAGE, Constants.QUALIPHARM_INVENTORY_MSG));
        //then
        inventoryResponse  = inventoryController.addNewInventory(inventoryDTOs);
        Assertions.assertEquals(inventoryResponse.get(Constants.MESSAGE), Constants.QUALIPHARM_INVENTORY_MSG);
    }

    @Test
    @DisplayName("Add new Medication Controller")
    void addNewMedication() {
        //given
        MedicationInventoryDTO medicationInventoryDTO = TestDataProvider.getMedicationInventoryDTO();
        //when
        when(inventoryService.addNewMedication(medicationInventoryDTO)).thenReturn(Map.of(Constants.MESSAGE, Constants.QUALIPHARM_MEDICATION_MSG));
        //then
        inventoryResponse  = inventoryController.addNewMedication(medicationInventoryDTO);
        Assertions.assertEquals(inventoryResponse.get(Constants.MESSAGE), Constants.QUALIPHARM_MEDICATION_MSG);
    }

    @Test
    @DisplayName("Spice login Controller")
    void loginSpice() throws NoSuchAlgorithmException, InvalidKeyException {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        Map<String, String> responseMap = new HashMap<String, String>();
        responseMap.put(Constants.USERNAME, TestConstants.USER_NAME);
        responseMap.put(Constants.TOKEN, TestConstants.TOKEN);
        //when
        when(inventoryService.loginSpice(requestDTO)).thenReturn(responseMap);
        //then
        inventoryResponse = inventoryService.loginSpice(requestDTO);
        Assertions.assertEquals(inventoryResponse.get(Constants.USERNAME), TestConstants.USER_NAME);
        Assertions.assertEquals(inventoryResponse.get(Constants.TOKEN), TestConstants.TOKEN);
    }

    @Test
    @DisplayName("Inventory Status Controller")
    void getInventoryStatus() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        //when
        when(inventoryService.getInventoryStatus(requestDTO)).thenReturn(Map.of(Constants.IS_QUALIPHARM_ENABLED, Constants.BOOLEAN_TRUE));
        //then
        inventorySuccessResponse = inventoryController.getInventoryStatus(requestDTO);
        Assertions.assertEquals(inventorySuccessResponse.getStatusCode(), HttpStatus.OK);
    }
}
