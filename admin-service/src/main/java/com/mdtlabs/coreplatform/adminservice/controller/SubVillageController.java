package com.mdtlabs.coreplatform.adminservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;

/**
 * <p>
 * The SubVillageController class is a REST controller that handles requests related to sub village operations.
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 07, 2026
 */
@RestController
@RequestMapping
public class SubVillageController {

    private final SubVillageService subVillageService;

    public SubVillageController(SubVillageService subVillageService) {
        this.subVillageService = subVillageService;
    }

    /**
     * <p>
     * Returns the sub village details based on the respective sub village id.
     * </p>
     * <p>
     * <b>Response includes SS Assignment Information:</b>
     * If the sub-village is assigned to a Shasthya Shebika (SS), the response will include:
     * <ul>
     *   <li>{@code assignedShasthyaShebikaId} - The internal ID of the assigned SS</li>
     *   <li>{@code assignedShasthyaShebikaName} - The name of the assigned SS</li>
     *   <li>{@code assignedShasthyaShebikaSsId} - The SS identifier (SS01, SS02, etc.)</li>
     * </ul>
     * If the sub-village is not assigned to any SS, these fields will be {@code null}.
     * </p>
     *
     * @param id - the sub village id.
     * @return - SubVillage details of sub village, including SS assignment information if applicable.
     */
    @GetMapping("/sub-village/{id}")
    public SuccessResponse<SubVillageDTO> getSubVillageDetails(@PathVariable Long id) {
        SubVillageDTO subVillage = subVillageService.getSubVillageDetailsBySubVillageId(id);
        return new SuccessResponse<>(SuccessCode.GET_SUB_VILLAGE, subVillage, HttpStatus.OK);
    }
}

