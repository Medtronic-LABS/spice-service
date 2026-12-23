package com.mdtlabs.coreplatform.spiceservice.immunisation.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;

/**
 * Interface for Immunisation Service operations.
 * <p>
 * This interface defines the contract for services handling operations related to Immunisation Service.
 * It includes methods for creating, list, create summary for Immunisation Service,
 * and fetching lists and sequences of Immunisation.
 * </p>
 *
 * @author Premkalyan Sekar
 * @since Created on Feb 14, 2025.
 */
public interface ImmunisationService {

    /**
     * <p>
     *     Create or Update the patient Immunisation resource and its details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to create immunisation.
     * @return SuccessResponse containing the retrieved {@link Map<String, String>}.
     */
    Map<String, String> createOrUpdateImmunisation(ImmunisationRequestDTO requestDTO);

    /**
     * <p>
     *     Retrieves the list of Immunisation details with respect to patient details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to fetch immunisation details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationDTO}.
     */
    List<ImmunisationDTO> getImmunisation(RequestDTO requestDTO);

    /**
     * <p>
     *     Get the immunisation summary details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to get immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    ImmunisationSummaryDTO getImmunisationSummary(RequestDTO requestDTO);

    /**
     * <p>
     *     Method used to Create the immunisation summary details.
     * </p>
     *
     * @param request  - RequestDTO holds param data to create immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    Map<String, String> createImmunisationSummary(ImmunisationSummaryDTO request);
}
