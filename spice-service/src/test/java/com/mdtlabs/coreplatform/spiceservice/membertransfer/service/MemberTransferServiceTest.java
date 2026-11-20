package com.mdtlabs.coreplatform.spiceservice.membertransfer.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferSearchDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.service.impl.MemberTransferServiceImpl;

@ExtendWith(MockitoExtension.class)
class MemberTransferServiceTest {

    @InjectMocks
    private MemberTransferServiceImpl service;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;
    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Test
    void missingLocationIdsAreRejectedBeforeAnySearch() {
        MemberTransferSearchDTO request = new MemberTransferSearchDTO();
        assertThrows(BadRequestException.class, () -> service.getMemberList(request));
    }
}
