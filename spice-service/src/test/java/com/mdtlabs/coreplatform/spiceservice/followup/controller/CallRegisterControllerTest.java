package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CallRegisterDetailDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.util.Date;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for {@link CallRegisterController}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CallRegisterControllerTest {

    @InjectMocks
    private CallRegisterController callRegisterController;

    @Mock
    private FollowUpService followUpService;

    @Test
    void updateCallRegister_returnsSuccessResponseWithUpdatedDetail() {
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest();
        CallRegisterDetailDTO responseDto = buildCallRegisterDetailResponse();

        when(followUpService.updateCallRegister(request)).thenReturn(responseDto);

        SuccessResponse<CallRegisterDetailDTO> response = callRegisterController.updateCallRegister(request);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        SuccessMessage<CallRegisterDetailDTO> body = (SuccessMessage<CallRegisterDetailDTO>) response.getBody();
        Assertions.assertNotNull(body);
        Assertions.assertTrue(body.isStatus());
        CallRegisterDetailDTO entity = (CallRegisterDetailDTO) body.getEntity();
        Assertions.assertNotNull(entity);
        Assertions.assertEquals(responseDto.getCallRegisterId(), entity.getCallRegisterId());
        Assertions.assertEquals(responseDto.getStatus(), entity.getStatus());
        Assertions.assertEquals(responseDto.getReason(), entity.getReason());
    }

    @Test
    void updateCallRegister_delegatesToFollowUpService() {
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest();
        CallRegisterDetailDTO responseDto = buildCallRegisterDetailResponse();

        when(followUpService.updateCallRegister(request)).thenReturn(responseDto);

        callRegisterController.updateCallRegister(request);

        ArgumentCaptor<CallRegisterDetailDTO> captor = ArgumentCaptor.forClass(CallRegisterDetailDTO.class);
        verify(followUpService).updateCallRegister(captor.capture());
        CallRegisterDetailDTO captured = captor.getValue();
        Assertions.assertEquals(request.getCallRegisterId(), captured.getCallRegisterId());
        Assertions.assertEquals(request.getStatus(), captured.getStatus());
        Assertions.assertEquals(request.getReferenceId(), captured.getReferenceId());
    }

    private static CallRegisterDetailDTO buildCallRegisterDetailRequest() {
        CallRegisterDetailDTO dto = new CallRegisterDetailDTO();
        dto.setCallRegisterId(38L);
        dto.setStatus(Constants.UN_SUCCESSFUL);
        dto.setCallDate(new Date());
        dto.setDuration(0.04);
        dto.setReason(Constants.WRONG_NUMBER);
        dto.setOtherReason("Testing");
        dto.setWrongNumber(true);
        dto.setReferenceId(1L);
        dto.setSpiceUserId(1342L);
        return dto;
    }

    private static CallRegisterDetailDTO buildCallRegisterDetailResponse() {
        CallRegisterDetailDTO dto = buildCallRegisterDetailRequest();
        dto.setFollowUpId(38L);
        dto.setIsSynced(true);
        return dto;
    }
}
