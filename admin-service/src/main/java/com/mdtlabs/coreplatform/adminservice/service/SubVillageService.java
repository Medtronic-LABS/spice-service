package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;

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

    /**
     * <p>
     * Retrieves a list of sub villages based on the criteria specified in the DataRequestDTO.
     * </p>
     *
     * @param request - The DataRequestDTO containing filtering criteria (countryId, districtId, chiefdomId, villageId, searchTerm).
     * @return       - A list of SubVillageDTO objects that match the criteria.
     */
    List<SubVillageDTO> getSubVillages(DataRequestDTO request);

    /**
     * <p>
     * Retrieves a list of sub villages by parent village ID with optional search term.
     * </p>
     *
     * @param villageId  - The ID of the parent village.
     * @param searchTerm - Optional search term for filtering by name.
     * @return          - A list of SubVillageDTO objects for the specified village.
     */
    List<SubVillageDTO> getSubVillagesByVillageId(Long villageId, String searchTerm);

    /**
     * <p>
     * Retrieves sub villages by a list of sub village IDs.
     * </p>
     *
     * @param ids - List of sub village IDs.
     * @return   - A list of SubVillageDTO objects matching the provided IDs.
     */
    List<SubVillageDTO> getSubVillagesByIds(List<Long> ids);

    /**
     * <p>
     * Retrieves sub villages that are not linked to health facilities.
     * </p>
     *
     * @param request - The DataRequestDTO containing filtering criteria.
     * @return       - A list of unlinked SubVillageDTO objects.
     */
    List<SubVillageDTO> getUnlinkedSubVillages(DataRequestDTO request);

    /**
     * <p>
     * Retrieves sub villages by a list of village IDs and returns them grouped by village ID.
     * </p>
     *
     * @param villageIds - List of village IDs.
     * @return          - A map where key is village ID and value is list of SubVillageDTO objects for that village.
     */
    Map<Long, List<SubVillageDTO>> getSubVillagesByVillageIds(List<Long> villageIds);
}

