package com.mdtlabs.coreplatform.spiceservice.Inventory.service;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.common.model.dto.spice.InventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationInventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;

/**
 * This is an interface to perform any actions in inventory related entities.
 */
public interface InventoryService {

    /**
     * This method adds a new inventory log.
     *
     * @param inventoryDTO - entity.
     * @return Map<String, String> - success response.
     */
    public Map<String, String> addNewInventory(List<InventoryDTO> inventoryDTO);

    /**
     * This method adds a new inventory log.
     *
     * @param medicationInventoryDTO - entity.
     * @return Map<String, String> - success response.
     */
    public Map<String, String> addNewMedication(MedicationInventoryDTO medicationInventoryDTO);

    /**
     * This method used to login into spice.
     *
     * @param requestDTO - requestDto.
     * @return Map<String, String> - userId and accessToken.
     */
    public Map<String, String> loginSpice(RequestDTO requestDTO) throws NoSuchAlgorithmException, InvalidKeyException;


    /**
     * This method used to get inventory status.
     *
     * @param requestDTO - requestDto.
     * @return Map<String, Boolean> - Qualipharm status
     */
    public Map<String, Boolean> getInventoryStatus(RequestDTO requestDTO);

}
