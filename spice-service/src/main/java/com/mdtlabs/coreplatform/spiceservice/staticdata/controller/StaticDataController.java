package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.util.List;

import com.mdtlabs.coreplatform.commonservice.common.annotations.ConfigureAppType;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MenuDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaFormDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Frequency;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * StaticDataController provides endpoints for getting static data like forms, etc.
 * It interacts with the service layer to perform necessary business logic and
 * returns appropriate responses to the client
 */
@RestController
@RequestMapping(value = "/static-data")
@Validated
public class StaticDataController {

    private final StaticDataService staticDataService;

    private final ConfigVersionService configVersionService;

    @Value("${app.version-code}")
    private int appVersionCode;

    @Value("${app.app-version}")
    private String appVersion;

    public StaticDataController(StaticDataService staticDataService, ConfigVersionService configVersionService) {
        this.staticDataService = staticDataService;
        this.configVersionService = configVersionService;
    }

    /**
     * Gets a user static data
     *
     * @return SuccessResponse<StaticUserDataResponseDTO>
     */
    @ConfigureAppType
    @PostMapping("/user-data")
    public SuccessResponse<StaticUserDataResponseDTO> getUserStatiCData() {
        StaticUserDataResponseDTO data = staticDataService.getUserStaticData();
        // UHIS-3199: absent when config.version.enabled is off (DTO is NON_NULL), so the payload is unchanged.
        configVersionService.currentOrLastKnown().ifPresent(data::setConfigVersion);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, data, HttpStatus.OK);
    }

    /**
     * UHIS-3199: lightweight handset poll for config changes. Memoized per pod, never an error when Redis is down.
     * The data is null when config.version.enabled is off or no version has been read yet.
     *
     * @return SuccessResponse<Long> the current config version
     */
    @GetMapping("/config-version")
    public SuccessResponse<Long> getConfigVersion() {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA,
                configVersionService.currentOrLastKnown().stream().boxed().findFirst().orElse(null), HttpStatus.OK);
    }

    /**
     * It provides end point to get the form data of workflow.
     *
     * @return SuccessResponse<List < FormMetaDTO>> Response of the end point.
     */
    @ConfigureAppType
    @PostMapping("/form-data")
    public SuccessResponse<List<FormMetaDTO>> getFormData(@RequestBody SearchRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getWorkflowFormDataForStaticData(request), HttpStatus.OK);
    }

    /**
     * It provides end point to get the meta data of workflow.
     *
     * @return SuccessResponse<List < FormMetaDTO>> Response of the end point.
     */
    @ConfigureAppType
    @PostMapping("/meta-data")
    public SuccessResponse<StaticMetaDataResponseDTO> getMetaData(@RequestBody SearchRequestDTO request) {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA,
                staticDataService.getMetadata(request.getMetaNames()), HttpStatus.OK);
    }

    /**
     * Set metadata cache and returns a success response with
     * static metadata.
     *
     * @return A SuccessResponse object containing a StaticMetaDataResponseDTO object is being returned.
     */
    @PostMapping("/set-meta-data-cache")
    public SuccessResponse<StaticMetaDataResponseDTO> setMetaData() {
        // UHIS-3198: evict derived keys and bump config:version so the rebuild below is real and every pod follows.
        // No-op when config.version.enabled is off. Internal cold-cache loads call the service directly, never this.
        configVersionService.bump();
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA,
                staticDataService.setMetaDateCache(), HttpStatus.OK);
    }

    /**
     * Fetches mobile users and facilities data.
     *
     * @return SuccessResponse<StaticUserDataResponseDTO> - The response object containing the status code,
     * the data (mobile users and facilities), and the HTTP status.
     */
    @ConfigureAppType
    @PostMapping("/meta-data/users-and-facilities")
    public SuccessResponse<StaticUserDataResponseDTO> getMobileUsersAndFacilities() {
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getMobileUsersAndFacilities(), HttpStatus.OK);
    }

    /**
     * <p>
     * Validate app version for mobile API
     * </p>
     *
     * @param versionCodeReq - version code from mobile
     * @param appVersionReq  - app version name from mobile
     * @return User - response of the updated user
     */
    @PostMapping("/app-version")
    public SuccessResponse<Object> checkAppVersion(@RequestHeader("App-Version-Code") int versionCodeReq,
                                                   @RequestHeader("App-Version") String appVersionReq) {
        boolean response = staticDataService.checkAppVersion(versionCodeReq);
        if (response) {
            return new SuccessResponse<>(SuccessCode.APP_VERSION_UPTODATE, response, HttpStatus.OK);
        }
        return new SuccessResponse<>(SuccessCode.UPDATE_APP_VERSION, response
                , HttpStatus.OK, appVersion);
    }

    /**
     * <p>
     * Fetch meta form data based on form name.
     * </p>
     *
     * @param form - form name
     * @return Meta form Static data
     */
    @GetMapping("/get-meta-form")
    public SuccessResponse<MetaFormDTO> getMetaFormData(@RequestParam(Constants.FORM) String form) {
        return new SuccessResponse<>(SuccessCode.GET_META_DATA,
                staticDataService.getMetaFormData(form), HttpStatus.OK);
    }

    /**
     * <p>
     * Fetches the menu based on the provided search request.
     * </p>
     *
     * @param searchRequestDTO {@link SearchRequestDTO} the search request containing criteria for fetching the menu
     * @return {@link SuccessResponse<MenuDTO>} the response containing the menu data and HTTP status
     */
    @PostMapping("/menu")
    public SuccessResponse<MenuDTO> getMenu(@RequestBody SearchRequestDTO searchRequestDTO) {
        return new SuccessResponse<>(SuccessCode.GET_MENU,
                staticDataService.getMenu(searchRequestDTO), HttpStatus.OK);
    }

    /**
     * Gets all frequencies.
     *
     * @return List<Frequency>
     */
    @PostMapping("/frequencies")
    public List<Frequency> getAllFrequencies() {
        return staticDataService.getAllFrequencies();
    }

    /**
     * <p>
     *     Gets all meta details to mobile based on the type for TB medicalReview.
     * </p>
     *
     * @return List<StaticMetaDataResponseDTO> list meta-data details.
     */
    @ConfigureAppType
    @PostMapping("/meta-data/tb")
    public SuccessResponse<StaticMetaDataResponseDTO> getStaticMetaDataForTB() {
        List<String> metaNames = List.of(Constants.PRESENTING_COMPLAINTS, Constants.SYSTEMIC_EXAMINATION,
                Constants.META_COMORBIDITIES, Constants.DISEASE,
                Constants.PATIENT_TYPE, Constants.PATIENT_STATUS, Constants.TREATMENT_OUTCOME);
        return new SuccessResponse<>(SuccessCode.GET_USER_STATIC_DATA, staticDataService.getNonNCDMetaData(metaNames,
                Constants.TB),
                HttpStatus.OK);
    }

}
