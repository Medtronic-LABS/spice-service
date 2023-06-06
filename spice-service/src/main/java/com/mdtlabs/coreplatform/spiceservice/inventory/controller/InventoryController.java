package com.mdtlabs.coreplatform.spiceservice.inventory.controller;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.spice.InventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationInventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.inventory.service.InventoryService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * This class is a controller class to perform operation on Inventory entity.
 */
@RestController
@Validated
public class InventoryController {

    @Autowired
    private InventoryService inventoryService;

    /**
     * <p>
     * This method is used to add a new inventory.
     * </p>
     *
     * @param inventoryDTO Inventory
     * @return Map<String, String>
     */
    @PostMapping("/inventory/create")
    public Map<String, String> addNewInventory(@Valid @RequestBody List<InventoryDTO> inventoryDTO) {
        Logger.logInfo("In inventory controller, creating inventory");
        return inventoryService.addNewInventory(inventoryDTO);
    }

    /**
     * <p>
     * This method is used to add a new medication.
     * </p>
     *
     * @param medicationInventoryDTO medication
     * @return Map<String, String>
     */
    @PostMapping("/spice/create-medication")
    public Map<String, String> addNewMedication(@Valid @RequestBody MedicationInventoryDTO medicationInventoryDTO) {
        Logger.logInfo("In inventory controller, creating medication");
        return inventoryService.addNewMedication(medicationInventoryDTO);
    }

    /**
     * <p>
     * This method is used to add a new medication.
     * </p>
     *
     * @param requestDTO request
     * @return Map<String, String>
     */
    @PostMapping("/spice/login")
    public Map<String, String> loginSpice(@RequestBody RequestDTO requestDTO) throws NoSuchAlgorithmException, InvalidKeyException {
        Logger.logInfo("In inventory controller, login spice");
        return inventoryService.loginSpice(requestDTO);
    }

    /**
     * <p>
     * This method is used to add a new medication.
     * </p>
     *
     * @param requestDTO request
     * @return Map<String, String>
     */
    @PostMapping("inventory/status")
    public SuccessResponse<InventoryDTO> getInventoryStatus(@RequestBody RequestDTO requestDTO) {
        Logger.logInfo("In inventory controller, getting inventory status");
        return new SuccessResponse<>(SuccessCode.INVENTORY_STATUS,
                inventoryService.getInventoryStatus(requestDTO), HttpStatus.OK);
    }
}
