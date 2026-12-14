package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MobileCallRegisterDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for call register operations (Spice v1.0).
 */
@RestController
@RequestMapping(value = "/call-register")
public class CallRegisterController {

    private final FollowUpService followUpService;

    public CallRegisterController(FollowUpService followUpService) {
        this.followUpService = followUpService;
    }

    /**
     * Initiates a call for a patient (Spice v1.0 POST /call-register).
     *
     * @param callRegisterDTO call type, patient track id (RelatedPerson FHIR id), and optional encounter id
     * @return initiated call register
     */
    @PostMapping
    public SuccessResponse<MobileCallRegisterDTO> initiateCallRegister(
            @RequestBody @Valid MobileCallRegisterDTO callRegisterDTO) {
        return new SuccessResponse<>(SuccessCode.CREATE_CALL_REGISTER,
                UpazilaScopeContextHolder.callScoped(callRegisterDTO.getUpazilaId(),
                        () -> followUpService.initiateCallRegister(callRegisterDTO)),
                HttpStatus.CREATED);
    }

    /**
     * Returns the logged-in user's active (initiated) call register, if any.
     *
     * @param upazilaId optional Upazila selected by the Tele Counsellor; scopes FHIR reads to its district
     * @return active call register
     */
    @GetMapping
    public SuccessResponse<MobileCallRegisterDTO> getActiveCallRegister(
            @RequestParam(required = false) Long upazilaId) {
        return new SuccessResponse<>(SuccessCode.GET_CALL_REGISTER,
                UpazilaScopeContextHolder.callScoped(upazilaId, followUpService::getActiveCallRegister),
                HttpStatus.OK);
    }

    /**
     * Updates call register with a single call detail (Spice v1.0).
     *
     * @param callRegisterDetailDTO call register detail payload
     * @return updated call register detail
     */
    @PutMapping
    public SuccessResponse<CallRegisterDetailDTO> updateCallRegister(
            @RequestBody CallRegisterDetailDTO callRegisterDetailDTO) {
        return new SuccessResponse<>(SuccessCode.CALL_REGISTER_UPDATE_MSG,
                UpazilaScopeContextHolder.callScoped(callRegisterDetailDTO.getUpazilaId(),
                        () -> followUpService.updateCallRegister(callRegisterDetailDTO)),
                HttpStatus.OK);
    }
}
