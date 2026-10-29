package com.mdtlabs.coreplatform.spiceservice.membertransfer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.service.impl.MemberTransferServiceImpl;

@ExtendWith(MockitoExtension.class)
class MemberTransferServiceImplTest {

    @InjectMocks
    private MemberTransferServiceImpl service;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;
    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    private MockedStatic<CommonUtil> commonUtil;
    private MockedStatic<UserContextHolder> contextHolder;

    @BeforeEach
    void setUp() {
        commonUtil = mockStatic(CommonUtil.class);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("Bearer t");
        commonUtil.when(CommonUtil::getClient).thenReturn("mob");
        contextHolder = mockStatic(UserContextHolder.class);
        UserContextDTO user = new UserContextDTO();
        user.setTenantId(5L);
        contextHolder.when(UserContextHolder::getUserDto).thenReturn(user);
    }

    @AfterEach
    void tearDown() {
        commonUtil.close();
        contextHolder.close();
    }

    private static MemberTransferMemberDTO card(String name, Long ssId, Long skId) {
        MemberTransferMemberDTO dto = new MemberTransferMemberDTO();
        dto.setMemberName(name);
        dto.setGender("male");
        dto.setShasthyaShebikaId(ssId);
        dto.setShasthyaKormiId(skId);
        return dto;
    }

    private void hierarchyIsValid() {
        when(adminServiceApiInterface.validateRegionHierarchy(anyString(), anyLong(), anyLong(), anyLong(),
                anyLong(), anyLong(), anyLong())).thenReturn(true);
    }

    @Test
    void returnsPageWithSsAndSkNamesResolvedAndTotalFromFhir() {
        hierarchyIsValid();
        when(fhirServiceApiInterface.getMemberTransferMembers("Bearer t", "mob", 2L, 4L, 6L, 20, 10, null, null, null, null))
                .thenReturn(new MemberTransferPageDTO(List.of(card("A", 7L, 99L), card("B", null, 99L)), 57));
        when(adminServiceApiInterface.getShasthyaShebikaNamesByIds("Bearer t", 5L, List.of(7L)))
                .thenReturn(Map.of(7L, "Rina SS"));
        UserResponseDTO sk = new UserResponseDTO();
        sk.setId(99L);
        sk.setFirstName("Salma");
        sk.setLastName("Begum");
        when(userServiceApiInterface.getUsersByIds("Bearer t", "mob", List.of(99L)))
                .thenReturn(ResponseEntity.ok(List.of(sk)));

        MemberTransferPageDTO result = service.getMemberList(1L, 2L, 3L, 4L, 6L, 20, 10, null, null, null);

        assertEquals(57, result.getTotalCount());
        assertEquals(2, result.getMembers().size());
        assertEquals("Rina SS", result.getMembers().get(0).getShasthyaShebikaName());
        assertEquals("Salma Begum", result.getMembers().get(0).getShasthyaKormiName());
        assertEquals("Salma Begum", result.getMembers().get(1).getShasthyaKormiName());
    }

    @Test
    void genderAndAgeRangeArePassedAsFhirFilters() {
        hierarchyIsValid();
        when(fhirServiceApiInterface.getMemberTransferMembers(anyString(), anyString(), anyLong(), anyLong(), anyLong(),
                anyInt(), anyInt(), any(), any(), any(), any())).thenReturn(new MemberTransferPageDTO(List.of(), 0));

        service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, " Female ", "19-35", null);
        verify(fhirServiceApiInterface).getMemberTransferMembers("Bearer t", "mob", 2L, 4L, 6L, 0, 20, "female", 19, 35, null);

        service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, null, "61 ", null);
        verify(fhirServiceApiInterface).getMemberTransferMembers("Bearer t", "mob", 2L, 4L, 6L, 0, 20, null, 61, null, null);

        service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, "other", "0-18", null);
        verify(fhirServiceApiInterface).getMemberTransferMembers("Bearer t", "mob", 2L, 4L, 6L, 0, 20, "other", null, 18, null);
    }

    @Test
    void searchTextIsTrimmedAndPassedWithDistrict() {
        hierarchyIsValid();
        when(fhirServiceApiInterface.getMemberTransferMembers(anyString(), anyString(), anyLong(), anyLong(), anyLong(),
                anyInt(), anyInt(), any(), any(), any(), any())).thenReturn(new MemberTransferPageDTO(List.of(), 0));

        service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, null, null, "  Amina ");
        verify(fhirServiceApiInterface).getMemberTransferMembers("Bearer t", "mob", 2L, 4L, 6L, 0, 20, null, null, null,
                "Amina");
        service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, null, null, "   ");
        verify(fhirServiceApiInterface).getMemberTransferMembers("Bearer t", "mob", 2L, 4L, 6L, 0, 20, null, null, null,
                null);
    }

    @Test
    void tooLongSearchIsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, null, null,
                "x".repeat(101)));
    }

    @Test
    void emptyPageSkipsNameLookupsButKeepsTotal() {
        hierarchyIsValid();
        when(fhirServiceApiInterface.getMemberTransferMembers(anyString(), anyString(), anyLong(), anyLong(), anyLong(),
                anyInt(), anyInt(), any(), any(), any(), any())).thenReturn(new MemberTransferPageDTO(List.of(), 40));

        MemberTransferPageDTO result = service.getMemberList(1L, 2L, 3L, 4L, 6L, 100, 20, null, null, null);
        assertTrue(result.getMembers().isEmpty());
        assertEquals(40, result.getTotalCount());
        verify(userServiceApiInterface, never()).getUsersByIds(any(), any(), anyList());
    }

    @Test
    void brokenHierarchyIsBadRequestAndNeverSearchesFhir() {
        when(adminServiceApiInterface.validateRegionHierarchy(anyString(), anyLong(), eq(1L), eq(2L), eq(3L),
                eq(4L), eq(6L))).thenReturn(false);

        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, null, null, null));
        verify(fhirServiceApiInterface, never()).getMemberTransferMembers(any(), any(), anyLong(), anyLong(), anyLong(),
                anyInt(), anyInt(), any(), any(), any(), any());
    }

    @Test
    void anyMissingLocationIdIsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.getMemberList(null, 2L, 3L, 4L, 6L, 0, 20, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, null, 0, 20, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 0L, 0, 20, null, null, null));
        verify(adminServiceApiInterface, never()).validateRegionHierarchy(any(), any(), any(), any(), any(), any(),
                any());
    }

    @Test
    void invalidPagingGenderOrAgeRangeIsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, -1, 20, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 0, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 101, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, "x", null, null));
        assertThrows(BadRequestException.class, () -> service.getMemberList(1L, 2L, 3L, 4L, 6L, 0, 20, null, "5-9", null));
        verify(adminServiceApiInterface, never()).validateRegionHierarchy(any(), any(), any(), any(), any(), any(),
                any());
    }
}
