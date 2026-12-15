package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionUploadResult;
import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.service.VillageService;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ProgramOrganizerUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiLinkStatusDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;

/**
 * <p>
 * The VillageController class is a REST controller that handles requests related to uploading village
 * data from a file.
 * </p>
 *
 * @author Divya S
 */
@RestController
@RequestMapping()
public class VillageController {

    private final VillageService villageService;

    public VillageController(VillageService villageService) {
        this.villageService = villageService;
    }

    /**
     * <p>
     * The function `downloadRegionFile` is a POST request handler that downloads a file and returns a success
     * response with the file bytes.
     * </p>
     *
     * @return The method is returning a SuccessResponse object with a byte array and HttpStatus.OK.
     */
    @PostMapping("/region-details/download-file")
    public byte[] downloadRegionFile(HttpServletResponse response, @RequestBody SearchRequestDTO request) {
        List<Long> villageIds = Objects.isNull(request.getVillageIds()) ? null : new ArrayList<>(request.getVillageIds());
        byte[] bytes = villageService.downloadRegionFile(request.getCountryId(), request.getAppTypes(), request.getSearchTerm(),
                request.getDivisionIds(), request.getDistrictIds(), request.getChiefdomIds(), villageIds);
        response.setContentType("applicatioapplication/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-disposition", "attachment;filename=" + "region.xlsx");
        response.setHeader("charset", "iso-8859-1");
        response.setContentLength(bytes.length);
        return bytes;
    }

    /**
     * <p>
     * The function`uploadRegionFile` in a Java controller class handles the uploading of a file containing
     * village data and returns a success response.
     * </p>
     *
     * @param multipartFile The `multipartFile` parameter is of type `MultipartFile` and represents the
     *                      file that is being uploaded. It is annotated with `@RequestParam` to indicate that it is a request
     *                      parameter and should be obtained from the request's multipart form data.
     * @param appTypes The appTypes is the List of String that represent Community or Non-Community.
     * @return {@link RegionUploadResult} in {@code entity}: per-touch matched/created
     *         (not distinct IDs). {@code created == 0} is the re-upload no-op signal.
     */
    @PostMapping("/region-details/upload-file")
    public SuccessResponse<RegionUploadResult> uploadRegionFile(@RequestParam("file") MultipartFile multipartFile,
            @RequestParam(Constants.APP_TYPES) List<String> appTypes,
            @RequestParam(value = "countryId", required = false) Long countryId) {
        RegionUploadResult result = villageService.uploadRegionFile(multipartFile, appTypes, countryId);
        return new SuccessResponse<>(SuccessCode.FILE_UPLOAD, result, HttpStatus.OK);
    }

    /**
     * <p>
     *     Returns the village member sequence count based on the respective village id.
     * </p>
     *
     * @param requestDTO request with village id
     * @return sequence number of patient.
     */
    @PostMapping("/village/member-sequence")
    public Long getMemberSequenceByVillageId(@RequestBody SearchRequestDTO requestDTO) {
        return villageService.getMemberSequenceByVillageId(requestDTO.getId());
    }

    /**
     * <p>
     *     Returns the village household sequence count based on the respective village id.
     * </p>
     *
     * @param requestDTO request with village id.
     * @return sequence number of household
     */
    @PostMapping("/village/household-sequence")
    public Long getHouseholdSequenceByVillageId(@RequestBody SearchRequestDTO requestDTO) {
        return villageService.getHouseholdSequenceByVillageId(requestDTO.getId());
    }

    /**
     * <p>
     *     Returns the village details based on the respective village id.
     * </p>
     *
     * @param requestDTO request with village id.
     * @return village details.
     */
    @PostMapping("/village")
    public VillageDTO getVillageDetails(@RequestBody SearchRequestDTO requestDTO) {
        return villageService.getVillageDetailsByVillageId(requestDTO.getId());
    }

    /**
     * <p>
     *     Lists active Program Organizer (PO) users assigned to any of the given villages (unions).
     *     Used by the SK creation/edit form to populate the "Program Organizer" dropdown, filtered
     *     to POs eligible for the SK's selected village(s).
     * </p>
     *
     * @param requestDTO Wraps the village (union) IDs selected for the SK.
     * @return Matching PO user summaries; empty list when no villageIds or no matches.
     */
    @PostMapping("/program-organizers/by-village-ids")
    public List<ProgramOrganizerUserSummaryDTO> getProgramOrganizersByVillageIds(@RequestBody DataRequestDTO requestDTO) {
        return villageService.getProgramOrganizersByVillageIds(requestDTO.getVillageIds());
    }

    /**
     * <p>
     *     Lists every active Shasthya Kormi (SK) assigned to any of the given villages (unions),
     *     linked and unlinked alike, each with its current linking status. Populates the SK picker
     *     on the Program Organizer form. The SK form's Program Organizer field is fed by
     *     {@code /program-organizers/by-village-ids}; both manage the same mapping.
     * </p>
     *
     * @param requestDTO Wraps the village (union) IDs selected in the PO form.
     * @return Matching SK candidates with linking status; empty list when no villageIds or no matches.
     */
    @PostMapping("/shasthya-kormi/link-status")
    public List<ShasthyaKormiLinkStatusDTO> getShasthyaKormiLinkStatus(@RequestBody DataRequestDTO requestDTO) {
        return villageService.getShasthyaKormiLinkStatus(requestDTO.getVillageIds());
    }
}
