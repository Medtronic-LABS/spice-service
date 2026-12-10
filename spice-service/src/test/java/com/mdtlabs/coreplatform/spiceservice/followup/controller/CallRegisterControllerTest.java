package com.mdtlabs.coreplatform.spiceservice.followup.controller;

import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.UpazilaScopeContextHolder;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MobileCallRegisterDTO;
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
    void initiateCallRegister_returnsCreatedResponse() {
        MobileCallRegisterDTO request = buildCallRegisterRequest();
        MobileCallRegisterDTO responseDto = buildCallRegisterResponse();

        when(followUpService.initiateCallRegister(request)).thenReturn(responseDto);

        SuccessResponse<MobileCallRegisterDTO> response = callRegisterController.initiateCallRegister(request);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.CREATED, response.getStatusCode());
        Assertions.assertNotNull(response.getBody());
        SuccessMessage<MobileCallRegisterDTO> body = (SuccessMessage<MobileCallRegisterDTO>) response.getBody();
        Assertions.assertTrue(body.isStatus());
        MobileCallRegisterDTO entity = (MobileCallRegisterDTO) body.getEntity();
        Assertions.assertEquals(50958L, entity.getId());
        Assertions.assertEquals("SCREENED", entity.getCallType());
        Assertions.assertEquals(1285L, entity.getPatientTrackId());
    }

    @Test
    void initiateCallRegister_delegatesToFollowUpService() {
        MobileCallRegisterDTO request = buildCallRegisterRequest();
        when(followUpService.initiateCallRegister(request)).thenReturn(buildCallRegisterResponse());

        callRegisterController.initiateCallRegister(request);

        ArgumentCaptor<MobileCallRegisterDTO> captor = ArgumentCaptor.forClass(MobileCallRegisterDTO.class);
        verify(followUpService).initiateCallRegister(captor.capture());
        Assertions.assertEquals(1285L, captor.getValue().getPatientTrackId());
        Assertions.assertEquals("SCREENED", captor.getValue().getCallType());
        Assertions.assertEquals("498779", captor.getValue().getEncounterId());
    }

    @Test
    void getActiveCallRegister_returnsOkResponse() {
        MobileCallRegisterDTO responseDto = buildCallRegisterResponse();
        when(followUpService.getActiveCallRegister()).thenReturn(responseDto);

        SuccessResponse<MobileCallRegisterDTO> response = callRegisterController.getActiveCallRegister(null);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        SuccessMessage<MobileCallRegisterDTO> body = (SuccessMessage<MobileCallRegisterDTO>) response.getBody();
        Assertions.assertTrue(body.isStatus());
        MobileCallRegisterDTO entity = (MobileCallRegisterDTO) body.getEntity();
        Assertions.assertEquals("AFRUZA", entity.getFirstName());
        Assertions.assertEquals("AKHTER", entity.getLastName());
    }

    @Test
    void getActiveCallRegister_returnsNullEntityWhenNoActiveCall() {
        when(followUpService.getActiveCallRegister()).thenReturn(null);

        SuccessResponse<MobileCallRegisterDTO> response = callRegisterController.getActiveCallRegister(null);

        Assertions.assertEquals(HttpStatus.OK, response.getStatusCode());
        SuccessMessage<MobileCallRegisterDTO> body = (SuccessMessage<MobileCallRegisterDTO>) response.getBody();
        Assertions.assertNull(body.getEntity());
    }

    @Test
    void initiateCallRegister_scopesDownstreamCallsToRequestUpazila() {
        MobileCallRegisterDTO request = buildCallRegisterRequest();
        request.setUpazilaId(1L);
        java.util.concurrent.atomic.AtomicReference<Long> seen = new java.util.concurrent.atomic.AtomicReference<>();
        when(followUpService.initiateCallRegister(request)).thenAnswer(invocation -> {
            seen.set(UpazilaScopeContextHolder.get());
            return buildCallRegisterResponse();
        });

        callRegisterController.initiateCallRegister(request);

        Assertions.assertEquals(1L, seen.get());
        Assertions.assertNull(UpazilaScopeContextHolder.get());
    }

    @Test
    void getActiveCallRegister_scopesToUpazilaParamAndClearsEvenOnFailure() {
        java.util.concurrent.atomic.AtomicReference<Long> seen = new java.util.concurrent.atomic.AtomicReference<>();
        when(followUpService.getActiveCallRegister()).thenAnswer(invocation -> {
            seen.set(UpazilaScopeContextHolder.get());
            throw new IllegalStateException("boom");
        });

        Assertions.assertThrows(IllegalStateException.class, () -> callRegisterController.getActiveCallRegister(1L));

        Assertions.assertEquals(1L, seen.get());
        Assertions.assertNull(UpazilaScopeContextHolder.get());
    }

    @Test
    void updateCallRegister_scopesToDetailUpazila_andLeavesNoScopeWithoutOne() {
        CallRegisterDetailDTO request = buildCallRegisterDetailRequest();
        java.util.concurrent.atomic.AtomicReference<Long> seen = new java.util.concurrent.atomic.AtomicReference<>();
        when(followUpService.updateCallRegister(request)).thenAnswer(invocation -> {
            seen.set(UpazilaScopeContextHolder.get());
            return buildCallRegisterDetailResponse();
        });

        callRegisterController.updateCallRegister(request);
        Assertions.assertNull(seen.get(), "no upazilaId -> legacy unscoped (_ALL) behaviour");

        request.setUpazilaId(1L);
        callRegisterController.updateCallRegister(request);
        Assertions.assertEquals(1L, seen.get());
        Assertions.assertNull(UpazilaScopeContextHolder.get());
    }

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

    private static MobileCallRegisterDTO buildCallRegisterRequest() {
        MobileCallRegisterDTO dto = new MobileCallRegisterDTO();
        dto.setPatientTrackId(1285L);
        dto.setCallType("SCREENED");
        dto.setEncounterId("498779");
        return dto;
    }

    private static MobileCallRegisterDTO buildCallRegisterResponse() {
        MobileCallRegisterDTO dto = new MobileCallRegisterDTO();
        dto.setId(50958L);
        dto.setFirstName("AFRUZA");
        dto.setLastName("AKHTER");
        dto.setPhoneNumber("1916959328");
        dto.setPatientTrackId(1285L);
        dto.setUnionId(44L);
        dto.setCallType("SCREENED");
        dto.setEncounterId("498779");
        return dto;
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
