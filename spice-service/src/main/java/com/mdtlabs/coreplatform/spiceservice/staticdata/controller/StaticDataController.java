package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicalReviewStaticDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MetaFormDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.StaticDataDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.StaticDataMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;

/**
 * <p>
 * StaticData Controller used to perform any action in the static data module like read and
 * write.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@RestController
@RequestMapping(value = "/static-data")
public class StaticDataController {

	@Autowired
	private StaticDataService staticDataService;

    @Value("${app.app-version}")
    private String appVersion;

	/**
	 * <p>
	 * Fetch all the static data for spice service.
	 * </p>
	 *
	 * @return StaticDataDTO containing required data.
	 */
	@GetMapping("/details")
	public SuccessResponse<StaticDataDTO> getStaticData(@RequestParam("cultureId") Long cultureId) {
		return new SuccessResponse<>(SuccessCode.GET_STATIC_DATA, staticDataService.getStaticData(cultureId),
			HttpStatus.OK);
	}

	@GetMapping("/meta-details")
	public SuccessResponse<StaticDataMetaDTO> getStaticMetaData(@RequestParam("cultureId") Long cultureId) {
		return new SuccessResponse<>(SuccessCode.GET_STATIC_DATA, staticDataService.getStaticMetaData(cultureId),
			HttpStatus.OK);
	}

	/**
	 * <p>
	 * Fetch all the medical review related data for spice service.
	 * </p>
	 * 
	 * @return Medical Review Static data
	 */
	@GetMapping("/medical-review")
	public SuccessResponse<MedicalReviewStaticDataDTO> getMedicalReviewStaticData(@RequestParam("cultureId") Long cultureId) {
		return new SuccessResponse<>(SuccessCode.GET_MEDICAL_REVIEW_STATIC_DATA,
				staticDataService.getMedicalReviewStaticData(cultureId), HttpStatus.OK);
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
	 * Clears static data.
	 * </p>
	 *
	 */
	@GetMapping("/clear")
	public void clearStaticData() {
		staticDataService.clearStaticData();
	}

	@GetMapping("/health-check")
	public SuccessResponse<Boolean> healthCheck() {
		return new SuccessResponse<>(SuccessCode.HEALTH_CHEACK, 
				Boolean.TRUE, HttpStatus.OK);
	}

    /**
     * <p>
     * Validate app version for mobile API
     * </p>
     *
     * @param appVersion - app version from mobile
     * @return User - response of the updated user
     */
    @PostMapping("/app-version")
    public SuccessResponse<Object> checkAppVersion(@RequestHeader("App-Version") String appVersionReq) {
        boolean response = staticDataService.checkAppVersion(appVersionReq);
        if (response) {
            return new SuccessResponse<>(SuccessCode.APP_VERSION_UPTODATE, response, HttpStatus.OK);
        }
        return new SuccessResponse<>(SuccessCode.UPDATE_APP_VERSION, response
                , HttpStatus.OK, appVersion);
    }

}
