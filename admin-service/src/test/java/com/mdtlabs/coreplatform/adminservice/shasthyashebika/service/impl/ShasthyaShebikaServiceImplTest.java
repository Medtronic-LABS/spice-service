package com.mdtlabs.coreplatform.adminservice.shasthyashebika.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.commonservice.common.SuccessMessage;

import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasRequestDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaKormiWithShebikasResponseDTO;
import com.mdtlabs.coreplatform.adminservice.repository.ShasthyaShebikaRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SsSubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaAssignmentDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.adminservice.model.dto.ShasthyaShebikaItemDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SsSubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

/**
 * <p>
 * Unit tests for ShasthyaShebikaServiceImpl.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ShasthyaShebikaServiceImplTest {

    private static final String AUTH_TOKEN = "Bearer test-token";
    
    private static final String CLIENT = "web";

    private static final String SUB_VILLAGE_1 = "Sub Village 1";

    private static final String SHASTIYA_KORMI = "SHASTIYA_KORMI";

    @Mock
    private ShasthyaShebikaRepository shasthyaShebikaRepository;

    @Mock
    private SsSubVillageRepository ssSubVillageRepository;

    @Mock
    private SubVillageService subVillageService;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private UserRepository userRepository;

    @Mock
    private com.mdtlabs.coreplatform.commonservice.common.audit.BulkAuditLogger bulkAuditLogger;

    @InjectMocks
    private ShasthyaShebikaServiceImpl shasthyaShebikaService;

    private ShasthyaShebikaAssignmentDTO assignmentDTO;
    private ShasthyaShebika ssEntity;
    private SubVillageDTO subVillageDTO;
    private UserContextDTO userContextDTO;

    @BeforeEach
    void setUp() {
        // Setup test data
        assignmentDTO = new ShasthyaShebikaAssignmentDTO();
        assignmentDTO.setName("Test SS");
        assignmentDTO.setPhoneNumber("+8801712345678");
        assignmentDTO.setSsId("SS01");
        assignmentDTO.setShasthyaKormiId(1L);
        assignmentDTO.setSubVillageIds(List.of(101L, 102L));

        ssEntity = new ShasthyaShebika();
        ssEntity.setId(1L);
        ssEntity.setName("Test SS");
        ssEntity.setPhoneNumber("+8801712345678");
        ssEntity.setSsId("SS01");
        ssEntity.setShasthyaKormiId(1L);
        ssEntity.setActive(true);
        ssEntity.setDeleted(false);
        ssEntity.setTenantId(1L);

        subVillageDTO = new SubVillageDTO();
        subVillageDTO.setId(101L);
        subVillageDTO.setName(SUB_VILLAGE_1);
        subVillageDTO.setCode("V001");

        userContextDTO = new UserContextDTO();
        userContextDTO.setId(1L);
        
        // Setup default mock for user validation
        UserResponseDTO mockUser = new UserResponseDTO();
        mockUser.setFirstName("Test");
        mockUser.setLastName("User");
        mockUser.setActive(true);
        Role role = new Role();
        role.setName(SHASTIYA_KORMI);
        mockUser.setRoles(Set.of(role));

        SuccessMessage<UserResponseDTO> successMessage = new SuccessMessage<>(true, "Success", mockUser, null, 200, null);
        ResponseEntity<SuccessMessage<UserResponseDTO>> response = ResponseEntity.ok(successMessage);

        when(userServiceApiInterface.getUserById(any(), any(), anyLong(), eq(false))).thenReturn(response);
        when(modelMapper.map(any(), any())).thenReturn(mockUser);
        ReflectionTestUtils.setField(shasthyaShebikaService, "self", shasthyaShebikaService);
    }

    @Test
    void testCreateShasthyaShebika_Success() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");

            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());
            // Mock validation - getSubVillagesByIds is called for validation
            SubVillageDTO subVillageDTO2 = new SubVillageDTO();
            subVillageDTO2.setId(102L);
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO, subVillageDTO2));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaShebikaDTO result = shasthyaShebikaService.createShasthyaShebika(assignmentDTO);

            assertNotNull(result);
            verify(shasthyaShebikaRepository, times(1)).save(any(ShasthyaShebika.class));
            verify(ssSubVillageRepository, times(1)).saveAll(anyList());
        }
    }

    @Test
    void testCreateShasthyaShebika_InvalidSsId() {
        assignmentDTO.setSsId("INVALID");

        assertThrows(BadRequestException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }

    @Test
    void testCreateShasthyaShebika_SsIdAlreadyAssigned() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");

            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.of(ssEntity));

            assertThrows(DataConflictException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
        }
    }

    @Test
    void testCreateShasthyaShebika_SubVillageAlreadyAssigned() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");

            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());
            // Mock validation - getSubVillagesByIds is called for validation
            SubVillageDTO subVillageDTO2 = new SubVillageDTO();
            subVillageDTO2.setId(102L);
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO, subVillageDTO2));

            SsSubVillage existingAssignment = new SsSubVillage();
            existingAssignment.setSubVillageId(101L);
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(List.of(existingAssignment));

            assertThrows(DataConflictException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
        }
    }

    @Test
    void testUpdateShasthyaShebika_Success() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(Collections.emptyList());
            // Mock validation - getSubVillagesByIds is called for validation
            SubVillageDTO subVillageDTO2 = new SubVillageDTO();
            subVillageDTO2.setId(102L);
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO, subVillageDTO2));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaShebikaDTO result = shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertNotNull(result);
            verify(shasthyaShebikaRepository, times(1)).save(any(ShasthyaShebika.class));
        }
    }

    @Test
    void testUpdateShasthyaShebika_NotFound() {
        when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(null);

        assertThrows(DataNotFoundException.class, () -> shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO));
    }

    @Test
    void testGetByShasthyaKormiId_Success() {
        List<Long> shasthyaKormiIds = List.of(1L, 2L);
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(List.of(ssEntity));
        when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaId(1L))
                .thenReturn(Collections.emptyList());
        when(subVillageService.getSubVillageBasicsByIds(anyList())).thenReturn(Collections.emptyList());
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

        Map<Long, List<ShasthyaShebikaDTO>> result = shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.containsKey(1L));
        assertTrue(result.containsKey(2L));
    }

    @Test
    void testGetByShasthyaKormiId_EmptyList() {
        Map<Long, List<ShasthyaShebikaDTO>> result = shasthyaShebikaService.getByShasthyaKormiIdList(Collections.emptyList());

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetByShasthyaKormiIdList_PopulatesAssignedAt() {
        List<Long> shasthyaKormiIds = List.of(1L);
        java.util.Date assignmentDate = new java.util.Date(1_700_000_000_000L);

        SsSubVillage assignment = new SsSubVillage();
        assignment.setShasthyaShebikaId(1L);
        assignment.setSubVillageId(101L);
        assignment.setCreatedAt(assignmentDate);
        assignment.setActive(true);

        SubVillageDTO fetchedSubVillage = new SubVillageDTO();
        fetchedSubVillage.setId(101L);
        fetchedSubVillage.setName(SUB_VILLAGE_1);

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(List.of(ssEntity));
        when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsDeletedFalse(List.of(1L)))
                .thenReturn(List.of(assignment));
        when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(fetchedSubVillage));
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class)))
                .thenAnswer(invocation -> new ShasthyaShebikaDTO());

        Map<Long, List<ShasthyaShebikaDTO>> result = shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds);

        assertEquals(1, result.get(1L).size());
        List<SubVillageDTO> subVillages = result.get(1L).get(0).getSubVillages();
        assertNotNull(subVillages);
        assertEquals(1, subVillages.size());
        assertEquals(assignmentDate, subVillages.get(0).getAssignedAt());
    }

    @Test
    void testGetByShasthyaKormiIdList_InactiveSs_PopulatesInactiveAssignmentsWithAssignedAt() {
        List<Long> shasthyaKormiIds = List.of(1L);
        java.util.Date assignmentDate = new java.util.Date(1_650_000_000_000L);

        ShasthyaShebika inactiveSs = new ShasthyaShebika();
        inactiveSs.setId(3L);
        inactiveSs.setName("Inactive SS");
        inactiveSs.setSsId("SS03");
        inactiveSs.setShasthyaKormiId(1L);
        inactiveSs.setActive(false);
        inactiveSs.setDeleted(false);

        SsSubVillage inactiveAssignment = new SsSubVillage();
        inactiveAssignment.setShasthyaShebikaId(3L);
        inactiveAssignment.setSubVillageId(105L);
        inactiveAssignment.setCreatedAt(assignmentDate);
        inactiveAssignment.setActive(false);

        SubVillageDTO fetchedSubVillage = new SubVillageDTO();
        fetchedSubVillage.setId(105L);
        fetchedSubVillage.setName(SUB_VILLAGE_1);

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(List.of(inactiveSs));
        when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsDeletedFalse(List.of(3L)))
                .thenReturn(List.of(inactiveAssignment));
        when(subVillageService.getSubVillageBasicsByIds(List.of(105L))).thenReturn(List.of(fetchedSubVillage));
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class)))
                .thenAnswer(invocation -> new ShasthyaShebikaDTO());

        Map<Long, List<ShasthyaShebikaDTO>> result = shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds);

        List<SubVillageDTO> subVillages = result.get(1L).get(0).getSubVillages();
        assertNotNull(subVillages);
        assertEquals(1, subVillages.size());
        assertEquals(assignmentDate, subVillages.get(0).getAssignedAt());
    }

    @Test
    void testGetByShasthyaKormiIdList_MultipleSs_BatchesSubVillageLookupInOneCall() {
        List<Long> shasthyaKormiIds = List.of(1L, 2L);

        ShasthyaShebika secondSs = new ShasthyaShebika();
        secondSs.setId(2L);
        secondSs.setName("Second SS");
        secondSs.setSsId("SS02");
        secondSs.setShasthyaKormiId(2L);
        secondSs.setActive(true);
        secondSs.setDeleted(false);

        java.util.Date firstAssignedAt = new java.util.Date(1_700_000_000_000L);
        java.util.Date secondAssignedAt = new java.util.Date(1_710_000_000_000L);

        SsSubVillage firstAssignment = new SsSubVillage();
        firstAssignment.setShasthyaShebikaId(1L);
        firstAssignment.setSubVillageId(101L);
        firstAssignment.setCreatedAt(firstAssignedAt);
        firstAssignment.setActive(true);

        SsSubVillage secondAssignment = new SsSubVillage();
        secondAssignment.setShasthyaShebikaId(2L);
        secondAssignment.setSubVillageId(102L);
        secondAssignment.setCreatedAt(secondAssignedAt);
        secondAssignment.setActive(true);

        SubVillageDTO subVillage101 = new SubVillageDTO();
        subVillage101.setId(101L);
        subVillage101.setName(SUB_VILLAGE_1);

        SubVillageDTO subVillage102 = new SubVillageDTO();
        subVillage102.setId(102L);
        subVillage102.setName("Sub Village 2");

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(List.of(ssEntity, secondSs));
        when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsDeletedFalse(List.of(1L, 2L)))
                .thenReturn(List.of(firstAssignment, secondAssignment));
        when(subVillageService.getSubVillageBasicsByIds(anyList()))
                .thenReturn(List.of(subVillage101, subVillage102));
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class)))
                .thenAnswer(invocation -> new ShasthyaShebikaDTO());

        Map<Long, List<ShasthyaShebikaDTO>> result = shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds);

        // Exactly one batched call across both SS, not one per SS (fixes N+1).
        verify(subVillageService, times(1)).getSubVillageBasicsByIds(anyList());

        List<SubVillageDTO> firstSsSubVillages = result.get(1L).get(0).getSubVillages();
        assertEquals(1, firstSsSubVillages.size());
        assertEquals(101L, firstSsSubVillages.get(0).getId());
        assertEquals(firstAssignedAt, firstSsSubVillages.get(0).getAssignedAt());

        List<SubVillageDTO> secondSsSubVillages = result.get(2L).get(0).getSubVillages();
        assertEquals(1, secondSsSubVillages.size());
        assertEquals(102L, secondSsSubVillages.get(0).getId());
        assertEquals(secondAssignedAt, secondSsSubVillages.get(0).getAssignedAt());

        // The per-SS DTOs must be independent copies, not the same shared template instance.
        assertNotSame(subVillage101, firstSsSubVillages.get(0));
    }

    @Test
    void testGetByShasthyaKormiIdList_IncludeDeletedFalse_DoesNotFetchDeleted() {
        List<Long> shasthyaKormiIds = List.of(1L);
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(Collections.emptyList());

        shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds, false);

        verify(shasthyaShebikaRepository, never()).findByShasthyaKormiIdInAndIsDeletedTrue(anyList());
    }

    @Test
    void testGetByShasthyaKormiIdList_IncludeDeleted_AppendsDeletedSsWithAssignmentsAtDeletion() {
        List<Long> shasthyaKormiIds = List.of(1L);
        java.util.Date deletionTime = new java.util.Date(1_700_000_000_000L);
        java.util.Date earlierRemovalTime = new java.util.Date(1_600_000_000_000L);
        java.util.Date assignmentCreationTime = new java.util.Date(1_500_000_000_000L);

        ShasthyaShebika deletedSs = new ShasthyaShebika();
        deletedSs.setId(9L);
        deletedSs.setName("Deleted SS");
        deletedSs.setSsId("SS09");
        deletedSs.setShasthyaKormiId(1L);
        deletedSs.setActive(false);
        deletedSs.setDeleted(true);
        deletedSs.setUpdatedAt(deletionTime);
        deletedSs.setUpdatedBy(7L);

        // Soft-deleted together with the SS -> assignment at deletion
        SsSubVillage assignmentAtDeletion = new SsSubVillage();
        assignmentAtDeletion.setShasthyaShebikaId(9L);
        assignmentAtDeletion.setSubVillageId(201L);
        assignmentAtDeletion.setCreatedAt(assignmentCreationTime);
        assignmentAtDeletion.setUpdatedAt(deletionTime);

        // Soft-deleted long before the SS deletion (edit removal) -> excluded
        SsSubVillage earlierRemovedAssignment = new SsSubVillage();
        earlierRemovedAssignment.setShasthyaShebikaId(9L);
        earlierRemovedAssignment.setSubVillageId(202L);
        earlierRemovedAssignment.setUpdatedAt(earlierRemovalTime);

        SubVillageDTO fetchedSubVillage = new SubVillageDTO();
        fetchedSubVillage.setId(201L);
        fetchedSubVillage.setName(SUB_VILLAGE_1);

        User deletingUser = new User();
        deletingUser.setId(7L);
        deletingUser.setFirstName("Admin");
        deletingUser.setLastName("User");

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(Collections.emptyList());
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedTrue(shasthyaKormiIds))
                .thenReturn(List.of(deletedSs));
        when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsDeletedTrue(List.of(9L)))
                .thenReturn(List.of(assignmentAtDeletion, earlierRemovedAssignment));
        when(userRepository.findAllById(Set.of(7L))).thenReturn(List.of(deletingUser));
        when(subVillageService.getSubVillageBasicsByIds(List.of(201L))).thenReturn(List.of(fetchedSubVillage));
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class)))
                .thenAnswer(invocation -> new ShasthyaShebikaDTO());

        Map<Long, List<ShasthyaShebikaDTO>> result =
                shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds, true);

        assertEquals(1, result.get(1L).size());
        ShasthyaShebikaDTO deletedDto = result.get(1L).get(0);
        assertEquals(Boolean.TRUE, deletedDto.getIsDeleted());
        assertEquals(deletionTime, deletedDto.getDeletedAt());
        assertEquals("Admin User", deletedDto.getDeletedByName());
        assertNotNull(deletedDto.getSubVillages());
        assertEquals(1, deletedDto.getSubVillages().size());
        assertEquals(201L, deletedDto.getSubVillages().get(0).getId());
        assertEquals(assignmentCreationTime, deletedDto.getSubVillages().get(0).getAssignedAt());
    }

    @Test
    void testGetByShasthyaKormiIdList_IncludeDeleted_NoDeletedSs() {
        List<Long> shasthyaKormiIds = List.of(1L);
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(Collections.emptyList());
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedTrue(shasthyaKormiIds))
                .thenReturn(Collections.emptyList());

        Map<Long, List<ShasthyaShebikaDTO>> result =
                shasthyaShebikaService.getByShasthyaKormiIdList(shasthyaKormiIds, true);

        assertTrue(result.get(1L).isEmpty());
        verify(userRepository, never()).findAllById(any());
    }

    @Test
    void testGetSubVillagesBySsId_Success() {
        when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaId(1L))
                .thenReturn(List.of(101L));
        when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));

        List<SubVillageDTO> result = shasthyaShebikaService.getSubVillagesBySsId(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void testGetSubVillagesBySsId_Empty() {
        when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaId(1L))
                .thenReturn(Collections.emptyList());

        List<SubVillageDTO> result = shasthyaShebikaService.getSubVillagesBySsId(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testRemoveShasthyaShebika_RecordsAuditWithOldState() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            List<Long> ssIds = List.of(1L);
            when(shasthyaShebikaRepository.findAuditStateByIds(ssIds))
                    .thenReturn(java.util.Collections.singletonList(new Object[]{1L, true, false}));
            when(ssSubVillageRepository.findAuditStateByShasthyaShebikaIds(ssIds))
                    .thenReturn(java.util.Collections.singletonList(new Object[]{10L, true, false}));

            shasthyaShebikaService.removeShasthyaShebika(ssIds);

            java.util.Map<String, Object> removed = java.util.Map.of("isActive", false, "isDeleted", true);
            verify(bulkAuditLogger).recordUpdate("ShasthyaShebika",
                    java.util.Map.of(1L, java.util.Map.of("isActive", true, "isDeleted", false)), removed, 1L);
            verify(bulkAuditLogger).recordUpdate("SsSubVillage",
                    java.util.Map.of(10L, java.util.Map.of("isActive", true, "isDeleted", false)), removed, 1L);
        }
    }

    @Test
    void testClearSubVillageAssignmentsByTenantId_RecordsAudit() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            when(ssSubVillageRepository.findAuditStateByHealthFacilityOrganizationId(5L))
                    .thenReturn(java.util.Collections.singletonList(new Object[]{java.math.BigInteger.valueOf(10L), true, false}));

            shasthyaShebikaService.clearSubVillageAssignmentsByTenantId(5L);

            verify(bulkAuditLogger).recordUpdate("SsSubVillage",
                    java.util.Map.of(10L, java.util.Map.of("isActive", true, "isDeleted", false)),
                    java.util.Map.of("isActive", false, "isDeleted", true), 1L);
        }
    }

    @Test
    void testRemoveShasthyaShebika_Success() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);

            List<Long> ssIds = List.of(1L, 2L);
            when(shasthyaShebikaRepository.softDeleteByIds(eq(ssIds), eq(1L), any(java.util.Date.class))).thenReturn(2);
            when(ssSubVillageRepository.softDeleteByShasthyaShebikaIds(eq(ssIds), eq(1L), any(java.util.Date.class)))
                    .thenReturn(0);

            shasthyaShebikaService.removeShasthyaShebika(ssIds);

            verify(shasthyaShebikaRepository, times(1)).softDeleteByIds(eq(ssIds), eq(1L), any(java.util.Date.class));
            verify(ssSubVillageRepository, times(1))
                    .softDeleteByShasthyaShebikaIds(eq(ssIds), eq(1L), any(java.util.Date.class));
        }
    }

    @Test
    void testActivateOrDeactivateShasthyaShebika_Deactivate_CallsRepositories() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            List<Long> ids = List.of(1L, 2L);
            ShasthyaShebika ss2 = new ShasthyaShebika();
            ss2.setId(2L);
            ss2.setTenantId(1L);
            ss2.setDeleted(false);
            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(ids))
                    .thenReturn(List.of(ssEntity, ss2));
            when(shasthyaShebikaRepository.activateOrDeactivateByIds(ids, false, 1L)).thenReturn(2);
            when(ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(ids, false, 1L)).thenReturn(0);

            shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ids, false);

            verify(shasthyaShebikaRepository).activateOrDeactivateByIds(ids, false, 1L);
            verify(ssSubVillageRepository).activateOrDeactivateByShasthyaShebikaIds(ids, false, 1L);
        }
    }

    @Test
    void testActivateOrDeactivateShasthyaShebika_Deactivate_SyncsManagedEntities() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            List<Long> ids = List.of(1L, 2L);
            ssEntity.setActive(true);
            ShasthyaShebika ss2 = new ShasthyaShebika();
            ss2.setId(2L);
            ss2.setTenantId(1L);
            ss2.setActive(true);
            ss2.setDeleted(false);
            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(ids))
                    .thenReturn(List.of(ssEntity, ss2));
            when(shasthyaShebikaRepository.activateOrDeactivateByIds(ids, false, 1L)).thenReturn(2);

            shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ids, false);

            // The bulk update bypasses the persistence context, so the managed entities must be updated too.
            // Otherwise a later read in the same transaction returns them as still active.
            assertFalse(ssEntity.isActive());
            assertFalse(ss2.isActive());
            assertEquals(Long.valueOf(1L), ss2.getUpdatedBy());
        }
    }

    @Test
    void testActivateOrDeactivateShasthyaShebika_IdNotFound_ThrowsDataNotFoundException() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            List<Long> ids = List.of(1L, 99L);
            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(ids)).thenReturn(List.of(ssEntity));

            assertThrows(DataNotFoundException.class,
                    () -> shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ids, true));
            verify(shasthyaShebikaRepository, never()).activateOrDeactivateByIds(anyList(), anyBoolean(), anyLong());
        }
    }

    @Test
    void testActivateOrDeactivateShasthyaShebika_TenantMismatch_ThrowsDataNotFoundException() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(2L);

            List<Long> ids = List.of(1L);
            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(ids)).thenReturn(List.of(ssEntity));

            assertThrows(DataNotFoundException.class,
                    () -> shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ids, false));
            verify(shasthyaShebikaRepository, never()).activateOrDeactivateByIds(anyList(), anyBoolean(), anyLong());
        }
    }

    @Test
    void testActivateOrDeactivateShasthyaShebika_NullTenantContext_SkipsTenantCheck() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(null);

            List<Long> ids = List.of(1L);
            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(ids)).thenReturn(List.of(ssEntity));
            when(shasthyaShebikaRepository.activateOrDeactivateByIds(ids, true, 1L)).thenReturn(1);
            when(ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(ids, true, 1L)).thenReturn(0);

            shasthyaShebikaService.activateOrDeactivateShasthyaShebika(ids, true);

            verify(shasthyaShebikaRepository).activateOrDeactivateByIds(ids, true, 1L);
        }
    }

    @Test
    void testIsSsIdAvailableForSk_Available() {
        when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                .thenReturn(Optional.empty());

        boolean result = shasthyaShebikaService.isSsIdAvailableForSk("SS01", 1L);

        assertTrue(result);
    }

    @Test
    void testIsSsIdAvailableForSk_NotAvailable() {
        when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                .thenReturn(Optional.of(ssEntity));

        boolean result = shasthyaShebikaService.isSsIdAvailableForSk("SS01", 1L);

        assertFalse(result);
    }

    @Test
    void testGetUnavailableSubVillageIds() {
        SsSubVillage assignment = new SsSubVillage();
        assignment.setSubVillageId(101L);
        when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(List.of(101L, 102L)))
                .thenReturn(List.of(assignment));

        List<Long> result = shasthyaShebikaService.getUnavailableSubVillageIds(List.of(101L, 102L));

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(101L, result.get(0));
    }

    @Test
    void testIsSubVillageAvailable_Available() {
        when(ssSubVillageRepository.findBySubVillageIdAndEffectiveToIsNull(101L))
                .thenReturn(Optional.empty());

        boolean result = shasthyaShebikaService.isSubVillageAvailable(101L);

        assertTrue(result);
    }

    @Test
    void testIsSubVillageAvailable_NotAvailable() {
        SsSubVillage assignment = new SsSubVillage();
        assignment.setSubVillageId(101L);
        when(ssSubVillageRepository.findBySubVillageIdAndEffectiveToIsNull(101L))
                .thenReturn(Optional.of(assignment));

        boolean result = shasthyaShebikaService.isSubVillageAvailable(101L);

        assertFalse(result);
    }

    @Test
    void testIsSubVillageAvailable_Null() {
        boolean result = shasthyaShebikaService.isSubVillageAvailable(null);

        assertFalse(result);
    }

    @Test
    void testCreateShasthyaShebika_NullSsId() {
        assignmentDTO.setSsId(null);

        assertThrows(BadRequestException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }

    @Test
    void testCreateShasthyaShebika_EmptySsId() {
        assignmentDTO.setSsId("");

        assertThrows(BadRequestException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }

    @Test
    void testCreateShasthyaShebika_WithoutSubVillages() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            assignmentDTO.setSubVillageIds(null);

            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(subVillageService.getSubVillageBasicsByIds(anyList())).thenReturn(Collections.emptyList());
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaShebikaDTO result = shasthyaShebikaService.createShasthyaShebika(assignmentDTO);

            assertNotNull(result);
            verify(shasthyaShebikaRepository, times(1)).save(any(ShasthyaShebika.class));
            verify(ssSubVillageRepository, times(0)).saveAll(anyList());
        }
    }

    @Test
    void testCreateShasthyaShebika_SubVillageNotFound() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());
            // Return only one sub-village when two are requested - validation should fail
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO)); // Only returning 101, missing 102

            assertThrows(DataNotFoundException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
        }
    }

    @Test
    void testUpdateShasthyaShebika_ChangeSsId() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            ssEntity.setSsId("SS01");
            assignmentDTO.setSsId("SS02");

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS02", 1L))
                    .thenReturn(Optional.empty());
            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(1L))
                    .thenReturn(Collections.emptyList());
            // Mock sub-village validation
            SubVillageDTO subVillageDTO2 = new SubVillageDTO();
            subVillageDTO2.setId(102L);
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO, subVillageDTO2));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaShebikaDTO result = shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertNotNull(result);
            verify(shasthyaShebikaRepository, times(1)).save(any(ShasthyaShebika.class));
        }
    }

    @Test
    void testUpdateShasthyaShebika_WithSubVillageChanges() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            // Current assignments: [101L]
            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(List.of(101L));

            // New assignments: [102L] (removing 101L, adding 102L)
            SubVillageDTO subVillageDTO102 = new SubVillageDTO();
            subVillageDTO102.setId(102L);
            assignmentDTO.setSubVillageIds(List.of(102L));
            when(subVillageService.getSubVillageBasicsByIds(List.of(102L)))
                    .thenReturn(List.of(subVillageDTO102));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(List.of(102L)))
                    .thenReturn(Collections.emptyList());
            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsDeletedFalse(1L))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(ssSubVillageRepository.saveAll(anyList())).thenReturn(Collections.emptyList());
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaShebikaDTO result = shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertNotNull(result);
            verify(shasthyaShebikaRepository, times(1)).save(any(ShasthyaShebika.class));
            verify(ssSubVillageRepository, times(1)).saveAll(anyList());
            verify(ssSubVillageRepository, times(1)).findByShasthyaShebikaIdAndIsDeletedFalse(1L);
        }
    }

    @Test
    void testUpdateShasthyaShebika_RemovedVillageIsSoftDeleted() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(List.of(101L, 102L));

            assignmentDTO.setSubVillageIds(List.of(101L)); // 102 removed
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            SsSubVillage kept = new SsSubVillage();
            kept.setShasthyaShebikaId(1L);
            kept.setSubVillageId(101L);
            kept.setActive(true);
            kept.setDeleted(false);

            SsSubVillage removed = new SsSubVillage();
            removed.setShasthyaShebikaId(1L);
            removed.setSubVillageId(102L);
            removed.setActive(true);
            removed.setDeleted(false);

            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsDeletedFalse(1L))
                    .thenReturn(List.of(kept, removed));

            shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertTrue(removed.isDeleted());
            assertFalse(removed.isActive());
            assertFalse(kept.isDeleted());
            assertTrue(kept.isActive());
            verify(ssSubVillageRepository, times(1)).saveAll(anyList());
        }
    }

    @Test
    void testUpdateShasthyaShebika_ReactivationReusesInactiveVillageAssignment() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            ssEntity.setActive(true);
            assignmentDTO.setIsActive(true);
            assignmentDTO.setSubVillageIds(List.of(101L));

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(List.of(101L));
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            SsSubVillage inactiveExisting = new SsSubVillage();
            inactiveExisting.setShasthyaShebikaId(1L);
            inactiveExisting.setSubVillageId(101L);
            inactiveExisting.setActive(false);
            inactiveExisting.setDeleted(false);
            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsDeletedFalse(1L))
                    .thenReturn(List.of(inactiveExisting));

            shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertTrue(inactiveExisting.isActive());
            assertFalse(inactiveExisting.isDeleted());
            verify(ssSubVillageRepository, times(1)).saveAll(anyList());
            verify(ssSubVillageRepository, never()).findBySubVillageIdAndEffectiveToIsNull(101L);
        }
    }

    @Test
    void testUpdateShasthyaShebika_EmptySubVillageList_DeletesAllExistingAssignments() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            assignmentDTO.setSubVillageIds(Collections.emptyList());
            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            SsSubVillage first = new SsSubVillage();
            first.setShasthyaShebikaId(1L);
            first.setSubVillageId(101L);
            first.setActive(true);
            first.setDeleted(false);

            SsSubVillage second = new SsSubVillage();
            second.setShasthyaShebikaId(1L);
            second.setSubVillageId(102L);
            second.setActive(true);
            second.setDeleted(false);

            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsDeletedFalse(1L))
                    .thenReturn(List.of(first, second));

            shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertTrue(first.isDeleted());
            assertTrue(second.isDeleted());
            assertFalse(first.isActive());
            assertFalse(second.isActive());
            verify(ssSubVillageRepository, times(1)).saveAll(anyList());
        }
    }

    @Test
    void testUpdateShasthyaShebika_NewSubVillageUnavailable() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(Collections.emptyList());
            // Mock sub-village validation
            SubVillageDTO subVillageDTO2 = new SubVillageDTO();
            subVillageDTO2.setId(102L);
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO, subVillageDTO2));

            SsSubVillage existingAssignment = new SsSubVillage();
            existingAssignment.setSubVillageId(102L);
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(List.of(existingAssignment));

            assertThrows(DataConflictException.class, () -> shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO));
        }
    }

    @Test
    void testGetSubVillagesBySsId_Null() {
        List<SubVillageDTO> result = shasthyaShebikaService.getSubVillagesBySsId(null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testRemoveShasthyaShebika_NullList() {
        shasthyaShebikaService.removeShasthyaShebika(null);

        verify(shasthyaShebikaRepository, times(0)).softDeleteByIds(anyList(), anyLong(), any(java.util.Date.class));
    }

    @Test
    void testRemoveShasthyaShebika_EmptyList() {
        shasthyaShebikaService.removeShasthyaShebika(Collections.emptyList());

        verify(shasthyaShebikaRepository, times(0)).findByIdInAndIsActiveTrueAndIsDeletedFalse(anyList());
    }

    @Test
    void testRemoveShasthyaShebika_WithAssignments() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);

            List<Long> ssIds = List.of(1L);

            when(shasthyaShebikaRepository.softDeleteByIds(eq(ssIds), eq(1L), any(java.util.Date.class))).thenReturn(1);
            when(ssSubVillageRepository.softDeleteByShasthyaShebikaIds(eq(ssIds), eq(1L), any(java.util.Date.class)))
                    .thenReturn(1);

            shasthyaShebikaService.removeShasthyaShebika(ssIds);

            verify(shasthyaShebikaRepository, times(1)).softDeleteByIds(eq(ssIds), eq(1L), any(java.util.Date.class));
            verify(ssSubVillageRepository, times(1))
                    .softDeleteByShasthyaShebikaIds(eq(ssIds), eq(1L), any(java.util.Date.class));
        }
    }

    @Test
    void testRemoveShasthyaShebikasByKormiId_NullKormiId() {
        shasthyaShebikaService.removeShasthyaShebikasByKormiId(null);

        verify(shasthyaShebikaRepository, never()).findByShasthyaKormiIdInAndIsDeletedFalse(anyList());
        verify(shasthyaShebikaRepository, never()).softDeleteByIds(anyList(), anyLong(), any(java.util.Date.class));
    }

    @Test
    void testRemoveShasthyaShebikasByKormiId_NoShebikas_DoesNotSoftDelete() {
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                .thenReturn(Collections.emptyList());

        shasthyaShebikaService.removeShasthyaShebikasByKormiId(1L);

        verify(shasthyaShebikaRepository, times(1)).findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L));
        verify(shasthyaShebikaRepository, never()).softDeleteByIds(anyList(), anyLong(), any(java.util.Date.class));
        verify(ssSubVillageRepository, never())
                .softDeleteByShasthyaShebikaIds(anyList(), anyLong(), any(java.util.Date.class));
    }

    @Test
    void testRemoveShasthyaShebikasByKormiId_SoftDeletesAllShebikasAndAssignments() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);

            ShasthyaShebika ss2 = new ShasthyaShebika();
            ss2.setId(2L);
            ss2.setShasthyaKormiId(1L);
            ss2.setDeleted(false);
            when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                    .thenReturn(List.of(ssEntity, ss2));

            List<Long> ssIds = List.of(1L, 2L);
            when(shasthyaShebikaRepository.softDeleteByIds(eq(ssIds), eq(1L), any(java.util.Date.class))).thenReturn(2);
            when(ssSubVillageRepository.softDeleteByShasthyaShebikaIds(eq(ssIds), eq(1L), any(java.util.Date.class)))
                    .thenReturn(3);

            shasthyaShebikaService.removeShasthyaShebikasByKormiId(1L);

            // Both the SS rows and their sub-village assignments are released for reassignment.
            verify(shasthyaShebikaRepository, times(1)).softDeleteByIds(eq(ssIds), eq(1L), any(java.util.Date.class));
            verify(ssSubVillageRepository, times(1))
                    .softDeleteByShasthyaShebikaIds(eq(ssIds), eq(1L), any(java.util.Date.class));
        }
    }

    @Test
    void testRemoveShasthyaShebikasByKormiId_RecordsAuditWithOldState() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class)) {
            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);

            when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                    .thenReturn(List.of(ssEntity));
            List<Long> ssIds = List.of(1L);
            when(shasthyaShebikaRepository.findAuditStateByIds(ssIds))
                    .thenReturn(Collections.singletonList(new Object[]{1L, true, false}));
            when(ssSubVillageRepository.findAuditStateByShasthyaShebikaIds(ssIds))
                    .thenReturn(Collections.singletonList(new Object[]{10L, true, false}));

            shasthyaShebikaService.removeShasthyaShebikasByKormiId(1L);

            Map<String, Object> removed = Map.of("isActive", false, "isDeleted", true);
            verify(bulkAuditLogger).recordUpdate("ShasthyaShebika",
                    Map.of(1L, Map.of("isActive", true, "isDeleted", false)), removed, 1L);
            verify(bulkAuditLogger).recordUpdate("SsSubVillage",
                    Map.of(10L, Map.of("isActive", true, "isDeleted", false)), removed, 1L);
        }
    }

    @Test
    void testRemoveShasthyaShebikasByKormiId_RepositoryThrows_PropagatesException() {
        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                .thenThrow(new RuntimeException("DB error"));

        assertThrows(RuntimeException.class, () -> shasthyaShebikaService.removeShasthyaShebikasByKormiId(1L));
    }

    @Test
    void testIsSsIdAvailableForSk_NullSsId() {
        boolean result = shasthyaShebikaService.isSsIdAvailableForSk(null, 1L);

        assertFalse(result);
    }

    @Test
    void testIsSsIdAvailableForSk_NullShasthyaKormiId() {
        boolean result = shasthyaShebikaService.isSsIdAvailableForSk("SS01", null);

        assertFalse(result);
    }

    @Test
    void testGetUnavailableSubVillageIds_Null() {
        List<Long> result = shasthyaShebikaService.getUnavailableSubVillageIds(null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetUnavailableSubVillageIds_Empty() {
        List<Long> result = shasthyaShebikaService.getUnavailableSubVillageIds(Collections.emptyList());

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetByShasthyaKormiId_Null() {
        Map<Long, List<ShasthyaShebikaDTO>> result = shasthyaShebikaService.getByShasthyaKormiIdList((List<Long>) null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetByShasthyaKormiId_SingleUser_Success() {
        // given
        Long shasthyaKormiId = 1L;
        List<Long> shasthyaKormiIds = List.of(shasthyaKormiId);
        ShasthyaShebikaDTO ssDTO = new ShasthyaShebikaDTO();
        ssDTO.setId(1L);
        ssDTO.setName("Test SS");
        ssDTO.setIsActive(true);
        Map<Long, List<ShasthyaShebikaDTO>> batchResult = new java.util.HashMap<>();
        batchResult.put(shasthyaKormiId, List.of(ssDTO));

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(List.of(ssEntity));
        when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsActiveTrueAndIsDeletedFalse(anyList()))
                .thenReturn(Collections.emptyList());
        when(subVillageService.getSubVillageBasicsByIds(anyList())).thenReturn(Collections.emptyList());
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(ssDTO);

        // when
        List<ShasthyaShebikaDTO> result = shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiId);

        // then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(ssDTO, result.get(0));
    }

    @Test
    void testGetByShasthyaKormiId_SingleUser_EmptyResult() {
        // given
        Long shasthyaKormiId = 1L;
        List<Long> shasthyaKormiIds = List.of(shasthyaKormiId);

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(Collections.emptyList());

        // when
        List<ShasthyaShebikaDTO> result = shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiId);

        // then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetByShasthyaKormiId_SingleUser_NullId() {
        // when
        List<ShasthyaShebikaDTO> result = shasthyaShebikaService.getByShasthyaKormiId(null);

        // then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetByShasthyaKormiId_SingleUser_MultipleSS() {
        // given
        Long shasthyaKormiId = 1L;
        List<Long> shasthyaKormiIds = List.of(shasthyaKormiId);
        
        ShasthyaShebika ss1 = new ShasthyaShebika();
        ss1.setId(1L);
        ss1.setShasthyaKormiId(shasthyaKormiId);
        ss1.setName("SS 1");
        
        ShasthyaShebika ss2 = new ShasthyaShebika();
        ss2.setId(2L);
        ss2.setShasthyaKormiId(shasthyaKormiId);
        ss2.setName("SS 2");

        ShasthyaShebikaDTO ssDTO1 = new ShasthyaShebikaDTO();
        ssDTO1.setId(1L);
        ssDTO1.setName("SS 1");
        ssDTO1.setIsActive(true);
        
        ShasthyaShebikaDTO ssDTO2 = new ShasthyaShebikaDTO();
        ssDTO2.setId(2L);
        ssDTO2.setName("SS 2");
        ssDTO2.setIsActive(true);

        when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(shasthyaKormiIds))
                .thenReturn(List.of(ss1, ss2));
        when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsActiveTrueAndIsDeletedFalse(anyList()))
                .thenReturn(Collections.emptyList());
        when(subVillageService.getSubVillageBasicsByIds(anyList())).thenReturn(Collections.emptyList());
        when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class)))
                .thenReturn(ssDTO1, ssDTO2);

        // when
        List<ShasthyaShebikaDTO> result = shasthyaShebikaService.getByShasthyaKormiId(shasthyaKormiId);

        // then
        assertNotNull(result);
        assertEquals(2, result.size());
    }

    @Test
    void testCreateOrUpdateKormiWithShebikas_NullRequest_ThrowsBadRequest() {
        assertThrows(BadRequestException.class, () ->
                shasthyaShebikaService.createOrUpdateKormiWithShebikas(null));
    }

    @Test
    void testCreateOrUpdateKormiWithShebikas_NullKormi_ThrowsBadRequest() {
        ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
        request.setShasthyaKormi(null);
        request.setShasthyaShebikas(Collections.emptyList());

        assertThrows(BadRequestException.class, () ->
                shasthyaShebikaService.createOrUpdateKormiWithShebikas(request));
    }

    @Test
    void testCreateOrUpdateKormiWithShebikas_CreateFlow_EmptyShebikas_Success() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getAuthCookie).thenReturn("cookie");
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
            UserRequestDTO kormi = new UserRequestDTO();
            kormi.setUsername("kormi1");
            kormi.setFirstName("Kormi");
            request.setShasthyaKormi(kormi);
            request.setShasthyaShebikas(Collections.emptyList());

            UserResponseDTO kormiResponse = new UserResponseDTO();
            kormiResponse.setId(1L);
            kormiResponse.setUsername("kormi1");
            when(userServiceApiInterface.addAdmin(any(), any(), any(), eq(false), any()))
                    .thenReturn(ResponseEntity.ok(kormiResponse));

            when(shasthyaShebikaRepository.findByShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse(1L))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                    .thenReturn(Collections.emptyList());

            ShasthyaKormiWithShebikasResponseDTO result = shasthyaShebikaService.createOrUpdateKormiWithShebikas(request);

            assertNotNull(result);
            assertNotNull(result.getShasthyaKormi());
            assertEquals(1L, result.getShasthyaKormi().getId());
            assertEquals("kormi1", result.getShasthyaKormi().getUsername());
            assertNotNull(result.getShasthyaShebikas());
            assertTrue(result.getShasthyaShebikas().isEmpty());
            assertTrue(result.getShasthyaKormi().getShasthyaShebikas().isEmpty());
            verify(userServiceApiInterface, times(1)).addAdmin(any(), any(), any(), eq(false), any());
            verify(userServiceApiInterface, never()).getUserById(any(), any(), anyLong(), anyBoolean());
            verify(userServiceApiInterface, never()).getUserById(any(), any(), anyLong());
        }
    }

    // --------- validateShasthyaKormiUserExists (via createShasthyaShebika) ---------

    @Test
    void testCreateShasthyaShebika_NullShasthyaKormiId_ThrowsBadRequest() {
        assignmentDTO.setShasthyaKormiId(null);

        assertThrows(BadRequestException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }

    @Test
    void testValidateShasthyaKormiUserExists_UserNotFound_ThrowsDataNotFoundException() {
        when(userServiceApiInterface.getUserById(any(), any(), anyLong(), eq(false)))
                .thenReturn(ResponseEntity.ok(new SuccessMessage<>(true, "OK", null, null, 200, null)));

        assertThrows(DataNotFoundException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }

    @Test
    void testValidateShasthyaKormiUserExists_UserInactive_ThrowsDataNotFoundException() {
        UserResponseDTO mockUser = new UserResponseDTO();
        mockUser.setActive(false);
        Role role = new Role();
        role.setName(SHASTIYA_KORMI);
        mockUser.setRoles(Set.of(role));
        when(userServiceApiInterface.getUserById(any(), any(), anyLong(), eq(false)))
                .thenReturn(ResponseEntity.ok(new SuccessMessage<>(true, "OK", mockUser, null, 200, null)));
        when(modelMapper.map(any(), any(Class.class))).thenReturn(mockUser);
        when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                .thenReturn(Optional.empty());

        assertThrows(DataNotFoundException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }

    @Test
    void testValidateShasthyaKormiUserExists_NoShasthyaKormiRole_ThrowsBadRequest() {
        try (MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            UserResponseDTO mockUser = new UserResponseDTO();
            mockUser.setActive(true);
            Role otherRole = new Role();
            otherRole.setName("OTHER_ROLE");
            mockUser.setRoles(Set.of(otherRole));
            when(userServiceApiInterface.getUserById(any(), any(), anyLong(), eq(false)))
                    .thenReturn(ResponseEntity.ok(new SuccessMessage<>(true, "OK", mockUser, null, 200, null)));
            when(modelMapper.map(any(), any(Class.class))).thenReturn(mockUser);
            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());

            assertThrows(BadRequestException.class, () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
        }
    }

    // --------- updateShasthyaShebika - SK changed triggers validateShasthyaKormiUserExists ---------

    @Test
    void testUpdateShasthyaShebika_ShasthyaKormiIdChanged_ValidatesNewKormi() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            ssEntity.setShasthyaKormiId(1L);
            assignmentDTO.setShasthyaKormiId(2L); // different Kormi

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(Collections.emptyList());
            SubVillageDTO subVillageDTO2 = new SubVillageDTO();
            subVillageDTO2.setId(102L);
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L, 102L)))
                    .thenReturn(List.of(subVillageDTO, subVillageDTO2));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(Collections.emptyList());
            UserResponseDTO user2 = new UserResponseDTO();
            user2.setActive(true);
            Role role = new Role();
            role.setName(SHASTIYA_KORMI);
            user2.setRoles(Set.of(role));
            when(userServiceApiInterface.getUserById(any(), any(), eq(2L), eq(false)))
                    .thenReturn(ResponseEntity.ok(new SuccessMessage<>(true, "OK", user2, null, 200, null)));
            when(modelMapper.map(any(), any(Class.class))).thenReturn(user2);
            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 2L))
                    .thenReturn(Optional.empty());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaShebikaDTO result = shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertNotNull(result);
            verify(userServiceApiInterface).getUserById(any(), any(), eq(2L), eq(false));
        }
    }

    // --------- createOrUpdateKormiWithShebikas with shebikas (toAssignmentDTO exercised) ---------

    @Test
    void testCreateOrUpdateKormiWithShebikas_WithNewShebikaItems_CallsToAssignmentDTOAndCreates() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getAuthCookie).thenReturn("cookie");
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
            UserRequestDTO kormi = new UserRequestDTO();
            kormi.setUsername("kormi1");
            request.setShasthyaKormi(kormi);

            ShasthyaShebikaItemDTO item1 = new ShasthyaShebikaItemDTO();
            item1.setId(null);
            item1.setName("Shebika One");
            item1.setSsId("SS01");
            item1.setPhoneNumber("+8801711111111");
            item1.setSubVillageIds(null);
            request.setShasthyaShebikas(List.of(item1));

            UserResponseDTO kormiResponse = new UserResponseDTO();
            kormiResponse.setId(1L);
            kormiResponse.setUsername("kormi1");
            kormiResponse.setActive(true);
            Role skRole = new Role();
            skRole.setName(SHASTIYA_KORMI);
            kormiResponse.setRoles(Set.of(skRole));
            when(userServiceApiInterface.addAdmin(any(), any(), any(), eq(false), any()))
                    .thenReturn(ResponseEntity.ok(kormiResponse));

            ShasthyaShebika savedSs = new ShasthyaShebika();
            savedSs.setId(100L);
            savedSs.setName("Shebika One");
            savedSs.setSsId("SS01");
            savedSs.setShasthyaKormiId(1L);
            when(shasthyaShebikaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
            when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                    .thenReturn(Collections.emptyList(), List.of(savedSs));
            when(subVillageService.getSubVillageBasicsByIds(anyList())).thenReturn(Collections.emptyList());
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaKormiWithShebikasResponseDTO result = shasthyaShebikaService.createOrUpdateKormiWithShebikas(request);

            assertNotNull(result);
            assertNotNull(result.getShasthyaKormi());
            assertEquals(1L, result.getShasthyaKormi().getId());
            assertNotNull(result.getShasthyaShebikas());
            assertEquals(1, result.getShasthyaShebikas().size());
            // The post-sync Shebika list is attached to the returned Kormi user (not fetched by user-service)
            assertEquals(1, result.getShasthyaKormi().getShasthyaShebikas().size());
            verify(shasthyaShebikaRepository).saveAll(anyList());
            // No callback into user-service to re-validate the Kormi that addAdmin just returned
            verify(userServiceApiInterface, never()).getUserById(any(), any(), anyLong(), anyBoolean());
            verify(userServiceApiInterface, never()).getUserById(any(), any(), anyLong());
        }
    }

    @Test
    void testCreateOrUpdateKormiWithShebikas_WithNewShebikaItems_KormiWithoutSkRole_ThrowsBadRequest() {
        UserResponseDTO kormiResponse = new UserResponseDTO();
        kormiResponse.setId(1L);
        kormiResponse.setActive(true);
        Role otherRole = new Role();
        otherRole.setName("OTHER_ROLE");
        kormiResponse.setRoles(Set.of(otherRole));

        assertThrows(BadRequestException.class, () -> runKormiCreateWithOneNewShebika(kormiResponse));
        verify(shasthyaShebikaRepository, never()).saveAll(anyList());
    }

    @Test
    void testCreateOrUpdateKormiWithShebikas_WithNewShebikaItems_InactiveKormi_ThrowsDataNotFound() {
        UserResponseDTO kormiResponse = new UserResponseDTO();
        kormiResponse.setId(1L);
        kormiResponse.setActive(false);
        Role skRole = new Role();
        skRole.setName(SHASTIYA_KORMI);
        kormiResponse.setRoles(Set.of(skRole));

        assertThrows(DataNotFoundException.class, () -> runKormiCreateWithOneNewShebika(kormiResponse));
        verify(shasthyaShebikaRepository, never()).saveAll(anyList());
    }

    private void runKormiCreateWithOneNewShebika(UserResponseDTO kormiResponse) {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getAuthCookie).thenReturn("cookie");
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
            UserRequestDTO kormi = new UserRequestDTO();
            kormi.setUsername("kormi1");
            request.setShasthyaKormi(kormi);
            ShasthyaShebikaItemDTO item = new ShasthyaShebikaItemDTO();
            item.setName("Shebika One");
            item.setSsId("SS01");
            item.setPhoneNumber("+8801711111111");
            request.setShasthyaShebikas(List.of(item));

            when(userServiceApiInterface.addAdmin(any(), any(), any(), eq(false), any()))
                    .thenReturn(ResponseEntity.ok(kormiResponse));
            when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                    .thenReturn(Collections.emptyList());

            shasthyaShebikaService.createOrUpdateKormiWithShebikas(request);
        }
    }

    @Test
    void testCreateOrUpdateKormiWithShebikas_Update_DeactivatesShebikasNotInPayload() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getAuthCookie).thenReturn("cookie");
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            ShasthyaKormiWithShebikasRequestDTO request = new ShasthyaKormiWithShebikasRequestDTO();
            UserRequestDTO kormi = new UserRequestDTO();
            kormi.setId(1L);
            kormi.setUsername("kormi1");
            request.setShasthyaKormi(kormi);

            ShasthyaShebikaItemDTO itemKeep = new ShasthyaShebikaItemDTO();
            itemKeep.setId(10L);
            itemKeep.setName("Keep");
            itemKeep.setSsId("SS01");
            itemKeep.setPhoneNumber("+8801711111111");
            itemKeep.setSubVillageIds(null);
            request.setShasthyaShebikas(List.of(itemKeep));

            UserResponseDTO kormiResponse = new UserResponseDTO();
            kormiResponse.setId(1L);
            kormiResponse.setUsername("kormi1");
            when(userServiceApiInterface.updateAdmin(any(), any(), any(), eq(false), any()))
                    .thenReturn(ResponseEntity.ok(kormiResponse));

            ShasthyaShebika existingActive = new ShasthyaShebika();
            existingActive.setId(10L);
            existingActive.setShasthyaKormiId(1L);
            existingActive.setSsId("SS01");
            existingActive.setName("Keep");
            existingActive.setActive(true);
            existingActive.setDeleted(false);
            existingActive.setTenantId(1L);

            ShasthyaShebika toDrop = new ShasthyaShebika();
            toDrop.setId(20L);
            toDrop.setShasthyaKormiId(1L);
            toDrop.setSsId("SS02");
            toDrop.setName("Drop");
            toDrop.setActive(true);
            toDrop.setDeleted(false);
            toDrop.setTenantId(1L);

            when(shasthyaShebikaRepository.findByShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse(1L))
                    .thenReturn(List.of(existingActive, toDrop));
            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(List.of(20L)))
                    .thenReturn(List.of(toDrop));
            when(shasthyaShebikaRepository.activateOrDeactivateByIds(List.of(20L), false, 1L)).thenReturn(1);
            when(ssSubVillageRepository.activateOrDeactivateByShasthyaShebikaIds(List.of(20L), false, 1L)).thenReturn(0);

            when(shasthyaShebikaRepository.findByIdInAndIsDeletedFalse(List.of(10L)))
                    .thenReturn(List.of(existingActive));
            when(shasthyaShebikaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaId(10L)).thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.findByShasthyaKormiIdInAndIsDeletedFalse(List.of(1L)))
                    .thenReturn(List.of(existingActive, toDrop));
            when(ssSubVillageRepository.findByShasthyaShebikaIdInAndIsActiveTrueAndIsDeletedFalse(anyList()))
                    .thenReturn(Collections.emptyList());
            when(subVillageService.getSubVillageBasicsByIds(anyList())).thenReturn(Collections.emptyList());
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            ShasthyaKormiWithShebikasResponseDTO result = shasthyaShebikaService.createOrUpdateKormiWithShebikas(request);

            assertNotNull(result);
            verify(shasthyaShebikaRepository).activateOrDeactivateByIds(List.of(20L), false, 1L);
            verify(ssSubVillageRepository).activateOrDeactivateByShasthyaShebikaIds(List.of(20L), false, 1L);
            // A dropped active SS is only deactivated, never also soft-deleted in the same sync
            assertFalse(toDrop.isActive());
            verify(shasthyaShebikaRepository, never()).softDeleteByIds(any(), any(), any());
        }
    }

    // --------- clearSubVillageAssignmentsByTenantId ---------

    @Test
    void testClearSubVillageAssignmentsByTenantId_NullTenantId_DoesNothing() {
        shasthyaShebikaService.clearSubVillageAssignmentsByTenantId(null);

        verify(ssSubVillageRepository, never())
                .softDeleteByHealthFacilityOrganizationId(anyLong(), anyLong());
    }

    @Test
    void testClearSubVillageAssignmentsByTenantId_ValidTenantId_SoftDeletesCalled() {
        try (MockedStatic<UserContextHolder> userContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            when(ssSubVillageRepository.softDeleteByHealthFacilityOrganizationId(1L, 1L)).thenReturn(3);

            shasthyaShebikaService.clearSubVillageAssignmentsByTenantId(1L);

            verify(ssSubVillageRepository).softDeleteByHealthFacilityOrganizationId(1L, 1L);
        }
    }

    @Test
    void testClearSubVillageAssignmentsByTenantId_NoMatchingRecords_ReturnsZero() {
        try (MockedStatic<UserContextHolder> userContextHolderMock =
                     org.mockito.Mockito.mockStatic(UserContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            when(ssSubVillageRepository.softDeleteByHealthFacilityOrganizationId(99L, 1L)).thenReturn(0);

            shasthyaShebikaService.clearSubVillageAssignmentsByTenantId(99L);

            verify(ssSubVillageRepository).softDeleteByHealthFacilityOrganizationId(99L, 1L);
        }
    }

    // --- Effective-dating coverage (UHIS-2539 code review, PR feedback) ---

    @Test
    void testCreateShasthyaShebika_NormalAssign_EffectiveFromDefaultsToNow() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            assignmentDTO.setSubVillageIds(List.of(101L));
            // No effectiveFrom/effectiveTo on the request - the "normal assign" case.
            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            long before = System.currentTimeMillis();
            shasthyaShebikaService.createShasthyaShebika(assignmentDTO);
            long after = System.currentTimeMillis();

            org.mockito.ArgumentCaptor<List<SsSubVillage>> captor = org.mockito.ArgumentCaptor.forClass(List.class);
            verify(ssSubVillageRepository).saveAll(captor.capture());
            SsSubVillage saved = captor.getValue().get(0);

            assertNotNull(saved.getEffectiveFrom());
            assertTrue(saved.getEffectiveFrom().getTime() >= before && saved.getEffectiveFrom().getTime() <= after);
            assertNull(saved.getEffectiveTo());
            assertTrue(saved.isActive());
            assertFalse(saved.isDeleted());
        }
    }

    @Test
    void testCreateShasthyaShebika_BackdatedAssign_InsertedPreClosed() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class);
             MockedStatic<CommonUtil> commonUtilMock = org.mockito.Mockito.mockStatic(CommonUtil.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn(AUTH_TOKEN);
            commonUtilMock.when(CommonUtil::getClient).thenReturn(CLIENT);

            java.util.Date historicalFrom = new java.util.Date(0L);
            java.util.Date historicalTo = new java.util.Date(86_400_000L);
            assignmentDTO.setSubVillageIds(List.of(101L));
            assignmentDTO.setEffectiveFrom(historicalFrom);
            assignmentDTO.setEffectiveTo(historicalTo);

            when(shasthyaShebikaRepository.findBySsIdAndShasthyaKormiIdAndIsActiveTrueAndIsDeletedFalse("SS01", 1L))
                    .thenReturn(Optional.empty());
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));
            when(ssSubVillageRepository.findBySubVillageIdInAndEffectiveToIsNull(anyList()))
                    .thenReturn(Collections.emptyList());
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            shasthyaShebikaService.createShasthyaShebika(assignmentDTO);

            org.mockito.ArgumentCaptor<List<SsSubVillage>> captor = org.mockito.ArgumentCaptor.forClass(List.class);
            verify(ssSubVillageRepository).saveAll(captor.capture());
            SsSubVillage saved = captor.getValue().get(0);

            // A historical assignment recovered by migration, already over by the time it's
            // recorded, must land pre-closed - not as a currently-open row.
            assertEquals(historicalFrom, saved.getEffectiveFrom());
            assertEquals(historicalTo, saved.getEffectiveTo());
            assertEquals(historicalTo, saved.getDeletedAt());
            assertFalse(saved.isActive());
            assertTrue(saved.isDeleted());
        }
    }

    @Test
    void testUpdateShasthyaShebika_Reactivation_ClearsEffectiveToAndAppliesRequestedFrom() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            java.util.Date requestedFrom = new java.util.Date(0L);
            assignmentDTO.setSubVillageIds(List.of(101L));
            assignmentDTO.setEffectiveFrom(requestedFrom);

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(List.of(101L));
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            SsSubVillage inactiveExisting = new SsSubVillage();
            inactiveExisting.setShasthyaShebikaId(1L);
            inactiveExisting.setSubVillageId(101L);
            inactiveExisting.setActive(false);
            inactiveExisting.setDeleted(false);
            inactiveExisting.setEffectiveTo(new java.util.Date());
            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsDeletedFalse(1L))
                    .thenReturn(List.of(inactiveExisting));

            shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertTrue(inactiveExisting.isActive());
            assertFalse(inactiveExisting.isDeleted());
            assertNull(inactiveExisting.getEffectiveTo());
            assertEquals(requestedFrom, inactiveExisting.getEffectiveFrom());
        }
    }

    @Test
    void testUpdateShasthyaShebika_Close_StampsRequestedEffectiveTo() {
        try (MockedStatic<UserContextHolder> userContextHolderMock = org.mockito.Mockito.mockStatic(UserContextHolder.class);
             MockedStatic<UserSelectedTenantContextHolder> tenantContextHolderMock = org.mockito.Mockito.mockStatic(UserSelectedTenantContextHolder.class)) {

            userContextHolderMock.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
            tenantContextHolderMock.when(UserSelectedTenantContextHolder::get).thenReturn(1L);

            java.util.Date requestedTo = new java.util.Date(0L);
            assignmentDTO.setSubVillageIds(List.of(101L)); // 102 removed
            assignmentDTO.setEffectiveTo(requestedTo);

            when(shasthyaShebikaRepository.findByIdAndIsActiveTrueAndIsDeletedFalse(1L)).thenReturn(ssEntity);
            when(ssSubVillageRepository.findSubVillageIdsByShasthyaShebikaIdIncludingInactive(1L))
                    .thenReturn(List.of(101L, 102L));
            when(subVillageService.getSubVillageBasicsByIds(List.of(101L))).thenReturn(List.of(subVillageDTO));
            when(shasthyaShebikaRepository.save(any(ShasthyaShebika.class))).thenReturn(ssEntity);
            when(modelMapper.map(any(ShasthyaShebika.class), any(Class.class))).thenReturn(new ShasthyaShebikaDTO());

            SsSubVillage kept = new SsSubVillage();
            kept.setShasthyaShebikaId(1L);
            kept.setSubVillageId(101L);
            kept.setActive(true);
            kept.setDeleted(false);

            SsSubVillage removed = new SsSubVillage();
            removed.setShasthyaShebikaId(1L);
            removed.setSubVillageId(102L);
            removed.setActive(true);
            removed.setDeleted(false);

            when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsDeletedFalse(1L))
                    .thenReturn(List.of(kept, removed));

            shasthyaShebikaService.updateShasthyaShebika(1L, assignmentDTO);

            assertEquals(requestedTo, removed.getEffectiveTo());
            assertEquals(requestedTo, removed.getDeletedAt());
            assertFalse(removed.isActive());
            assertTrue(removed.isDeleted());
            assertNull(kept.getEffectiveTo());
        }
    }

    @Test
    void testValidateAssignmentDTO_EffectiveToBeforeEffectiveFrom_ThrowsBadRequest() {
        assignmentDTO.setEffectiveFrom(new java.util.Date(86_400_000L));
        assignmentDTO.setEffectiveTo(new java.util.Date(0L)); // before effectiveFrom

        assertThrows(BadRequestException.class,
                () -> shasthyaShebikaService.createShasthyaShebika(assignmentDTO));
    }
}

