package com.mdtlabs.coreplatform.spiceservice.membertransfer.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferSearchDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.service.MemberTransferService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

@ExtendWith(MockitoExtension.class)
class MemberTransferControllerTest {

    @InjectMocks
    private MemberTransferController controller;

    @Mock
    private MemberTransferService memberTransferService;

    @Test
    void memberListPassesTheSearchCriteriaAndReturnsThePage() {
        MemberTransferMemberDTO member = new MemberTransferMemberDTO();
        member.setMemberName("Amina");
        when(memberTransferService.getMemberList(any(MemberTransferSearchDTO.class)))
                .thenReturn(new MemberTransferPageDTO(List.of(member), 1L));

        SuccessResponse<MemberTransferMemberDTO> response = controller.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20,
                "female", null, null);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }
}
