package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionOptionDTO;
import com.mdtlabs.coreplatform.adminservice.service.RegionLookupService;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * Country-wide Division → District → Upazila → Union → Village lookups for the Member Transfer search.
 * <p>
 * Unlike the assignment-scoped lists elsewhere, these are intentionally not limited to the caller's
 * assigned region. Access is still governed by the {@code api_role_permission} entries for each path.
 * Mapping to storage: Upazila = {@code chiefdom}, Union = {@code village}, Village = {@code sub_village}.
 * </p>
 */
@RestController
@RequestMapping("/regions")
public class RegionLookupController {

    private final RegionLookupService regionLookupService;

    public RegionLookupController(RegionLookupService regionLookupService) {
        this.regionLookupService = regionLookupService;
    }

    /**
     * All active divisions in the country.
     */
    @GetMapping("/divisions")
    public SuccessResponse<RegionOptionDTO> getDivisions() {
        Logger.logInfo("In RegionLookupController, getting divisions");
        List<RegionOptionDTO> data = regionLookupService.getDivisions();
        return new SuccessResponse<>(SuccessCode.GET_DIVISION_LIST, data, (long) data.size(), HttpStatus.OK);
    }

    /**
     * Districts of the given division.
     *
     * @param divisionId division ID (required)
     */
    @GetMapping("/districts")
    public SuccessResponse<RegionOptionDTO> getDistricts(@RequestParam(required = false) Long divisionId) {
        Logger.logInfo("In RegionLookupController, getting districts for division: " + divisionId);
        List<RegionOptionDTO> data = regionLookupService.getDistricts(divisionId);
        return new SuccessResponse<>(SuccessCode.GET_REGION_DISTRICT_LIST, data, (long) data.size(), HttpStatus.OK);
    }

    /**
     * Upazilas of the given district.
     *
     * @param districtId district ID (required)
     */
    @GetMapping("/upazilas")
    public SuccessResponse<RegionOptionDTO> getUpazilas(@RequestParam(required = false) Long districtId) {
        Logger.logInfo("In RegionLookupController, getting upazilas for district: " + districtId);
        List<RegionOptionDTO> data = regionLookupService.getUpazilas(districtId);
        return new SuccessResponse<>(SuccessCode.GET_REGION_UPAZILA_LIST, data, (long) data.size(), HttpStatus.OK);
    }

    /**
     * Unions of the given upazila.
     *
     * @param upazilaId upazila ID (required)
     */
    @GetMapping("/unions")
    public SuccessResponse<RegionOptionDTO> getUnions(@RequestParam(required = false) Long upazilaId) {
        Logger.logInfo("In RegionLookupController, getting unions for upazila: " + upazilaId);
        List<RegionOptionDTO> data = regionLookupService.getUnions(upazilaId);
        return new SuccessResponse<>(SuccessCode.GET_REGION_UNION_LIST, data, (long) data.size(), HttpStatus.OK);
    }

    /**
     * Villages of the given union.
     *
     * @param unionId union ID (required)
     */
    @GetMapping("/villages")
    public SuccessResponse<RegionOptionDTO> getVillages(@RequestParam(required = false) Long unionId) {
        Logger.logInfo("In RegionLookupController, getting villages for union: " + unionId);
        List<RegionOptionDTO> data = regionLookupService.getVillages(unionId);
        return new SuccessResponse<>(SuccessCode.GET_REGION_VILLAGE_LIST, data, (long) data.size(), HttpStatus.OK);
    }

    /**
     * Whether the five selected locations form one Division → District → Upazila → Union → Village chain.
     * Used by spice-service before searching members; returns false instead of an error for a broken chain.
     *
     * @return true when every level exists and belongs to its parent
     */
    @GetMapping("/validate-hierarchy")
    public boolean validateHierarchy(@RequestParam(required = false) Long divisionId,
                                     @RequestParam(required = false) Long districtId,
                                     @RequestParam(required = false) Long upazilaId,
                                     @RequestParam(required = false) Long unionId,
                                     @RequestParam(required = false) Long villageId) {
        return regionLookupService.isValidHierarchy(divisionId, districtId, upazilaId, unionId, villageId);
    }
}
