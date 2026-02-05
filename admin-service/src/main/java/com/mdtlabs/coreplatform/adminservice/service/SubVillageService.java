package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;

/**
 * <p>
 * This is an interface class for SubVillage module you can implement this class in any
 * class.
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 05, 2026
 */
public interface SubVillageService {

    /**
     * <p>
     * Returns the sub village details based on respective sub village id.
     * </p>
     *
     * @param id - the sub village id.
     * @return   - SubVillage details of sub village.
     */
    SubVillageDTO getSubVillageDetailsBySubVillageId(Long id);

    /**
     * <p>
     * Generates a unique sub village code for a given village.
     * The code follows the pattern V001, V002, V003, etc.
     * </p>
     *
     * @param villageId - the parent village ID for which to generate the code.
     * @return         - A unique sub village code in the format VXXX.
     */
    String generateSubVillageCode(Long villageId);

    /**
     * <p>
     * Validates if a sub village code is valid (4 characters, alphanumeric).
     * </p>
     *
     * @param code - the code to validate.
     * @return     - true if valid, false otherwise.
     */
    boolean isValidSubVillageCode(String code);

    /**
     * <p>
     * Checks if a sub village code already exists for a specific village.
     * </p>
     *
     * @param code     - the code to check for uniqueness.
     * @param villageId - the ID of the parent village.
     * @return         - true if the code exists, false otherwise.
     */
    boolean isCodeExists(String code, Long villageId);
}

