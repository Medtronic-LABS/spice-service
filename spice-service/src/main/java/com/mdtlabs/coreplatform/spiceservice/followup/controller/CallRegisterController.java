package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
     * Updates call register with a single call detail (Spice v1.0).
     *
     * @param callRegisterDetailDTO call register detail payload
     * @return updated call register detail
     */
    @PutMapping
    public SuccessResponse<CallRegisterDetailDTO> updateCallRegister(
            @RequestBody CallRegisterDetailDTO callRegisterDetailDTO) {
        return new SuccessResponse<>(SuccessCode.CALL_REGISTER_UPDATE_MSG,
                followUpService.updateCallRegister(callRegisterDetailDTO),
                HttpStatus.OK);
    }
}
