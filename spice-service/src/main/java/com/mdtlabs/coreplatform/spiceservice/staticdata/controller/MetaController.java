package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * <p>
 * MetaController provides endpoints for retrieving metadata information.
 * This controller handles metadata-related API requests.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@RestController
@RequestMapping(value = "/meta")
@Validated
public class MetaController {

    private final StaticDataService staticDataService;

    public MetaController(StaticDataService staticDataService) {
        this.staticDataService = staticDataService;
    }

    /**
     * Retrieves the list of available Shasthya Shebika (SS) ID prefixes.
     * <p>
     * This endpoint returns metadata for SS ID format (SS01-SS50) which can be used
     * by the frontend for dropdown selection or validation purposes.
     * The SS IDs follow the format SS01, SS02, ..., SS50, where each Shasthya Kormi
     * can have up to 50 Shasthya Shebikas assigned.
     * </p>
     * <p>
     * The metadata is fetched from the meta table where type = 'Shasthya Shebika Prefix'.
     * Results are sorted by displayOrder.
     * </p>
     * <p>
     * Access: SUPER_ADMIN, SHASTIYA_KORMI
     * </p>
     *
     * @return A {@link SuccessResponse} containing the list of SS ID prefixes (SS01-SS50) as MetaDataDTO.
     */
    @GetMapping("/get-ss-prefix")
    public SuccessResponse<List<MetaDataDTO>> getShasthyaShebikaPrefix() {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, staticDataService.getShasthyaShebikaPrefix(), HttpStatus.OK);
    }
}

