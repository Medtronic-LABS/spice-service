package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.argThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ProgramOrganizerUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiLinkStatusDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;

/**
 * JUnit tests for VillageServiceImpl: handleVillage, handleSubVillage, getParentTenantId.
 */
@ExtendWith(MockitoExtension.class)
class VillageServiceImplTest {

    @Mock
    private ChiefdomRepository chiefdomRepository;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private DistrictRepository districtRepository;
    @Mock
    private DivisionRepository divisionRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private SubVillageRepository subVillageRepository;
    @Mock
    private VillageRepository villageRepository;
    @Mock
    private SubVillageService subVillageService;
    @Mock
    private RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;
    @Mock
    private CountryService countryService;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @InjectMocks
    private VillageServiceImpl villageService;

    @Mock
    private GeoScopeService geoScopeService;

    @BeforeEach
    void clearCache() {
        VillageServiceImpl.clearDisplayValuesCache();
    }

    // --------- getParentTenantId (private) ---------

    @Test
    void getParentTenantId_returnsParentTenantIdFromMap() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("getParentTenantId",
                Map.class, Long.class);
        method.setAccessible(true);

        Map<String, Map<String, Object>> entityMap = new HashMap<>();
        Map<String, Object> regionInfo = new HashMap<>();
        regionInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, 100L);
        regionInfo.put(FieldConstants.ID, 1L);
        entityMap.put("region1", regionInfo);

        Long result = (Long) method.invoke(villageService, entityMap, 999L);

        assertEquals(100L, result);
    }

    @Test
    void getParentTenantId_skipsNullRegionInfo_returnsFromNext() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("getParentTenantId",
                Map.class, Long.class);
        method.setAccessible(true);

        Map<String, Map<String, Object>> entityMap = new HashMap<>();
        entityMap.put("region1", null);
        Map<String, Object> regionInfo2 = new HashMap<>();
        regionInfo2.put(AdminConstants.KEY_PARENT_TENANT_ID, 200L);
        entityMap.put("region2", regionInfo2);

        Long result = (Long) method.invoke(villageService, entityMap, 999L);

        assertEquals(200L, result);
    }

    @Test
    void getParentTenantId_returnsDefaultWhenNoLongParentTenantId() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("getParentTenantId",
                Map.class, Long.class);
        method.setAccessible(true);

        Map<String, Map<String, Object>> entityMap = new HashMap<>();
        Map<String, Object> regionInfo = new HashMap<>();
        regionInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, "not-a-long");
        entityMap.put("region1", regionInfo);

        Long defaultId = 50L;
        Long result = (Long) method.invoke(villageService, entityMap, defaultId);

        assertEquals(defaultId, result);
    }

    @Test
    void getParentTenantId_returnsDefaultWhenMapEmpty() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("getParentTenantId",
                Map.class, Long.class);
        method.setAccessible(true);

        Map<String, Map<String, Object>> entityMap = new HashMap<>();
        Long defaultId = 50L;
        Long result = (Long) method.invoke(villageService, entityMap, defaultId);

        assertEquals(defaultId, result);
    }

    // --------- handleVillage (private) ---------

    private Object newHandleVillageRequest(String districtName, String chiefdomName, String villageName,
            String villageCode, Long countryId, Long districtId, Long chiefdomId,
            Map<String, Map<String, Map<String, Object>>> chiefdomVillage, boolean isCommunity) throws Exception {
        Constructor<?> constructor = declaredClass("HandleVillageRequest").getDeclaredConstructor(
                String.class, String.class, String.class, String.class,
                Long.class, Long.class, Long.class, Map.class, boolean.class);
        constructor.setAccessible(true);
        return constructor.newInstance(districtName, chiefdomName, villageName, villageCode,
                countryId, districtId, chiefdomId, chiefdomVillage, isCommunity);
    }

    private static Class<?> declaredClass(String simpleName) throws ClassNotFoundException {
        return Class.forName(VillageServiceImpl.class.getName() + "$" + simpleName);
    }

    /** handleVillage(HandleVillageRequest, UploadStats, int); invoke with {@code request, null, -1} outside an upload. */
    private Method handleVillageMethod() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleVillage",
                declaredClass("HandleVillageRequest"), declaredClass("UploadStats"), int.class);
        method.setAccessible(true);
        return method;
    }

    @Test
    void handleVillage_existingVillageInMap_community_returnsExistingId() throws Exception {
        Method method = handleVillageMethod();

        String districtName = "District1";
        String chiefdomName = "Chiefdom1";
        String villageName = "Village1";
        String villageCode = "V001";
        Long countryId = 1L;
        Long districtId = 10L;
        Long chiefdomId = 100L;
        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new HashMap<>();
        String key = districtName.toLowerCase() + "|" + chiefdomName.toLowerCase();
        Map<String, Map<String, Object>> villages = new HashMap<>();
        Map<String, Object> villageInfo = new HashMap<>();
        villageInfo.put(FieldConstants.ID, 500L);
        villageInfo.put(FieldConstants.CODE, villageCode);
        villages.put(villageName.toLowerCase(), villageInfo);
        chiefdomVillage.put(key, villages);

        Object request = newHandleVillageRequest(districtName, chiefdomName, villageName, villageCode,
                countryId, districtId, chiefdomId, chiefdomVillage, true);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertEquals(500L, result);
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void handleVillage_existingVillageInMap_nameMatchDifferentCode_skipsWithoutOverwriting() throws Exception {
        Method method = handleVillageMethod();

        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new HashMap<>();
        String key = "district1|chiefdom1";
        Map<String, Map<String, Object>> villages = new HashMap<>();
        Map<String, Object> villageInfo = new HashMap<>();
        villageInfo.put(FieldConstants.ID, 500L);
        villageInfo.put(FieldConstants.CODE, "V001");
        villages.put("village1", villageInfo);
        chiefdomVillage.put(key, villages);

        Object request = newHandleVillageRequest("District1", "Chiefdom1", "Village1", "V002",
                1L, 10L, 100L, chiefdomVillage, true);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertNull(result);
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void handleVillage_nameMatchInMap_skipsWhenStoredDbCodeDiffers() throws Exception {
        Method method = handleVillageMethod();

        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new HashMap<>();
        String key = "district1|chiefdom1";
        Map<String, Map<String, Object>> villages = new HashMap<>();
        Map<String, Object> villageInfo = new HashMap<>();
        villageInfo.put(FieldConstants.ID, 500L);
        villageInfo.put(FieldConstants.CODE, "");
        villages.put("village1", villageInfo);
        chiefdomVillage.put(key, villages);

        Village stored = new Village();
        stored.setId(500L);
        stored.setName("Village1");
        stored.setCode("V001");
        when(villageRepository.findById(500L)).thenReturn(java.util.Optional.of(stored));

        Object request = newHandleVillageRequest("District1", "Chiefdom1", "Village1", "V002",
                1L, 10L, 100L, chiefdomVillage, true);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertNull(result);
        verify(villageRepository, never()).save(any(Village.class));
        assertEquals("V001", stored.getCode());
    }

    @Test
    void handleVillage_existingVillageInDbByCode_doesNotInsert() throws Exception {
        Method method = handleVillageMethod();

        String districtName = "District1";
        String chiefdomName = "Chiefdom1";
        String villageName = "Village1";
        String villageCode = "V001";
        Long chiefdomId = 100L;
        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new HashMap<>();
        chiefdomVillage.put(districtName.toLowerCase() + "|" + chiefdomName.toLowerCase(), new HashMap<>());

        Village existing = new Village();
        existing.setId(501L);
        existing.setName(villageName);
        existing.setCode(villageCode);
        when(villageRepository.findByCodeAndChiefdomIdAndIsDeletedFalse(villageCode, chiefdomId)).thenReturn(existing);

        Object request = newHandleVillageRequest(districtName, chiefdomName, villageName, villageCode,
                1L, 10L, chiefdomId, chiefdomVillage, true);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertEquals(501L, result);
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void handleVillage_existingVillageInDbByCode_differentName_skipsWithoutRenaming() throws Exception {
        Method method = handleVillageMethod();

        Village existing = new Village();
        existing.setId(501L);
        existing.setName("Stored Village");
        existing.setCode("V001");
        when(villageRepository.findByCodeAndChiefdomIdAndIsDeletedFalse("V001", 100L)).thenReturn(existing);

        Object request = newHandleVillageRequest("District1", "Chiefdom1", "Typo Village", "V001",
                1L, 10L, 100L, new HashMap<>(), true);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertNull(result);
        verify(villageRepository, never()).save(any(Village.class));
        assertEquals("Stored Village", existing.getName());
    }

    @Test
    void handleVillage_newVillage_community_savesAndReturnsId() throws Exception {
        Method method = handleVillageMethod();

        String districtName = "District1";
        String chiefdomName = "Chiefdom1";
        String villageName = "NewVillage";
        String villageCode = "V002";
        Long countryId = 1L;
        Long districtId = 10L;
        Long chiefdomId = 100L;
        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new HashMap<>();
        String key = districtName.toLowerCase() + "|" + chiefdomName.toLowerCase();
        chiefdomVillage.put(key, new HashMap<>());

        Village savedVillage = new Village();
        savedVillage.setId(600L);
        when(villageRepository.save(any(Village.class))).thenReturn(savedVillage);

        Object request = newHandleVillageRequest(districtName, chiefdomName, villageName, villageCode,
                countryId, districtId, chiefdomId, chiefdomVillage, true);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertNotNull(result);
        assertEquals(600L, result);
        verify(villageRepository).save(any(Village.class));
    }

    @Test
    void handleVillage_newVillage_nonCommunity_savesAndReturnsId() throws Exception {
        Method method = handleVillageMethod();

        String districtName = "District1";
        String chiefdomName = "Chiefdom1";
        String villageName = "NewVillage";
        String villageCode = null;
        Long countryId = 1L;
        Long districtId = 10L;
        Long chiefdomId = 100L;
        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new HashMap<>();
        String key = districtName.toLowerCase() + "|" + chiefdomName.toLowerCase();
        chiefdomVillage.put(key, new HashMap<>());

        Village savedVillage = new Village();
        savedVillage.setId(700L);
        when(villageRepository.save(any(Village.class))).thenReturn(savedVillage);

        Object request = newHandleVillageRequest(districtName, chiefdomName, villageName, villageCode,
                countryId, districtId, chiefdomId, chiefdomVillage, false);
        Long result = (Long) method.invoke(villageService, request, null, -1);

        assertEquals(700L, result);
        verify(villageRepository).save(any(Village.class));
    }

    // --------- handleSubVillage (private) ---------

    private Method handleSubVillageMethod() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                declaredClass("HandleSubVillageRequest"), declaredClass("UploadStats"), int.class);
        method.setAccessible(true);
        return method;
    }

    private Object newHandleSubVillageRequest(String villageName, String subVillageName, String subVillageCode,
            Long villageId, Long countryId, Long districtId, Long chiefdomId) throws Exception {
        Constructor<?> constructor = declaredClass("HandleSubVillageRequest").getDeclaredConstructor(
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class, Map.class);
        constructor.setAccessible(true);
        return constructor.newInstance(villageName, subVillageName, subVillageCode, villageId, countryId,
                districtId, chiefdomId, new HashMap<Long, Object>());
    }

    private void invokeHandleSubVillage(String villageName, String subVillageName, String subVillageCode,
            Long villageId, Long countryId, Long districtId, Long chiefdomId) throws Exception {
        handleSubVillageMethod().invoke(villageService, newHandleSubVillageRequest(villageName, subVillageName,
                subVillageCode, villageId, countryId, districtId, chiefdomId), null, -1);
    }

    @Test
    void handleSubVillage_emptySubVillageName_returnsWithoutSaving() throws Exception {
        invokeHandleSubVillage("Village1", "", "V001", 100L, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_nullVillageId_returnsWithoutSaving() throws Exception {
        invokeHandleSubVillage("Village1", "SubVillage1", "V001", null, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_duplicateName_updatesBlankCodeAndSaves() throws Exception {
        Long villageId = 100L;
        SubVillage existing = new SubVillage();
        existing.setName("ExistingSub");
        existing.setCode(null);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse("V001", villageId)).thenReturn(null);
        when(subVillageRepository.findByNameIgnoreCaseAndVillageIdAndIsDeletedFalse("ExistingSub", villageId))
                .thenReturn(existing);
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageRepository.save(any(SubVillage.class))).thenAnswer(i -> i.getArgument(0));

        invokeHandleSubVillage("Village1", "ExistingSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository).save(argThat(sv -> "V001".equals(sv.getCode())));
    }

    @Test
    void handleSubVillage_duplicateCodeSameName_returnsWithoutSaving() throws Exception {
        Long villageId = 100L;
        SubVillage existing = new SubVillage();
        existing.setName("NewSub");
        existing.setCode("V001");
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse("V001", villageId)).thenReturn(existing);

        invokeHandleSubVillage("Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_duplicateCodeDifferentName_reportsConflictWithoutSaving() throws Exception {
        Long villageId = 100L;
        SubVillage existing = new SubVillage();
        existing.setName("Other");
        existing.setCode("V001");
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse("V001", villageId)).thenReturn(existing);

        invokeHandleSubVillage("Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_validInput_persistsSheetCodeAndSaves() throws Exception {
        Long villageId = 100L;
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse("V001", villageId)).thenReturn(null);
        when(subVillageRepository.findByNameIgnoreCaseAndVillageIdAndIsDeletedFalse("NewSub", villageId)).thenReturn(null);
        when(subVillageService.isCodeExists("V001", villageId)).thenReturn(false);
        when(subVillageRepository.save(any(SubVillage.class))).thenAnswer(i -> i.getArgument(0));

        invokeHandleSubVillage("Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository).save(argThat(sv -> "V001".equals(sv.getCode()) && "NewSub".equals(sv.getName())));
    }

    @Test
    void handleSubVillage_blankCode_skipsWithoutGenerating() throws Exception {
        Long villageId = 100L;

        invokeHandleSubVillage("Village1", "NewSub", "", villageId, 1L, 10L, 50L);

        verify(subVillageService, never()).generateSubVillageCode(villageId);
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    // --------- getProgramOrganizersByVillageIds ---------

    @Test
    void getProgramOrganizersByVillageIds_nullVillageIds_returnsEmptyListWithoutApiCall() {
        List<ProgramOrganizerUserSummaryDTO> result = villageService.getProgramOrganizersByVillageIds(null);

        assertTrue(result.isEmpty());
        verify(userServiceApiInterface, never()).getProgramOrganizersByVillageIds(any(), any(), any());
    }

    @Test
    void getProgramOrganizersByVillageIds_emptyVillageIds_returnsEmptyListWithoutApiCall() {
        List<ProgramOrganizerUserSummaryDTO> result = villageService.getProgramOrganizersByVillageIds(List.of());

        assertTrue(result.isEmpty());
        verify(userServiceApiInterface, never()).getProgramOrganizersByVillageIds(any(), any(), any());
    }

    @Test
    void getProgramOrganizersByVillageIds_success_returnsBody() {
        List<Long> villageIds = List.of(1L, 2L);
        ProgramOrganizerUserSummaryDTO poDto = new ProgramOrganizerUserSummaryDTO();
        poDto.setId(10L);
        poDto.setFirstName("Jane");
        List<ProgramOrganizerUserSummaryDTO> expected = List.of(poDto);

        try (MockedStatic<CommonUtil> commonUtilMock = mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");
            when(userServiceApiInterface.getProgramOrganizersByVillageIds(anyString(), anyString(), eq(villageIds)))
                    .thenReturn(new ResponseEntity<>(expected, HttpStatus.OK));

            List<ProgramOrganizerUserSummaryDTO> result = villageService.getProgramOrganizersByVillageIds(villageIds);

            assertEquals(expected, result);
        }
    }

    @Test
    void getProgramOrganizersByVillageIds_nullResponseBody_returnsEmptyList() {
        List<Long> villageIds = List.of(1L);

        try (MockedStatic<CommonUtil> commonUtilMock = mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");
            when(userServiceApiInterface.getProgramOrganizersByVillageIds(anyString(), anyString(), eq(villageIds)))
                    .thenReturn(ResponseEntity.ok(null));

            List<ProgramOrganizerUserSummaryDTO> result = villageService.getProgramOrganizersByVillageIds(villageIds);

            assertTrue(result.isEmpty());
        }
    }

    @Test
    void getProgramOrganizersByVillageIds_apiThrowsException_logsAndRethrows() {
        List<Long> villageIds = List.of(1L);
        RuntimeException expectedException = new RuntimeException("user-service unavailable");

        try (MockedStatic<CommonUtil> commonUtilMock = mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");
            when(userServiceApiInterface.getProgramOrganizersByVillageIds(anyString(), anyString(), eq(villageIds)))
                    .thenThrow(expectedException);

            RuntimeException thrown = assertThrows(RuntimeException.class,
                    () -> villageService.getProgramOrganizersByVillageIds(villageIds));

            assertEquals(expectedException, thrown);
        }
    }

    // --------- getShasthyaKormiLinkStatus ---------

    @Test
    void getShasthyaKormiLinkStatus_nullVillageIds_returnsEmptyListWithoutApiCall() {
        List<ShasthyaKormiLinkStatusDTO> result = villageService.getShasthyaKormiLinkStatus(null);

        assertTrue(result.isEmpty());
        verify(userServiceApiInterface, never()).getShasthyaKormiLinkStatus(any(), any(), any());
    }

    @Test
    void getShasthyaKormiLinkStatus_emptyVillageIds_returnsEmptyListWithoutApiCall() {
        List<ShasthyaKormiLinkStatusDTO> result = villageService.getShasthyaKormiLinkStatus(List.of());

        assertTrue(result.isEmpty());
        verify(userServiceApiInterface, never()).getShasthyaKormiLinkStatus(any(), any(), any());
    }

    @Test
    void getShasthyaKormiLinkStatus_success_returnsBody() {
        List<Long> villageIds = List.of(1L, 2L);
        ShasthyaKormiLinkStatusDTO skDto = new ShasthyaKormiLinkStatusDTO();
        skDto.setId(10L);
        skDto.setFirstName("Jane");
        List<ShasthyaKormiLinkStatusDTO> expected = List.of(skDto);

        try (MockedStatic<CommonUtil> commonUtilMock = mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");
            when(userServiceApiInterface.getShasthyaKormiLinkStatus(anyString(), anyString(), eq(villageIds)))
                    .thenReturn(new ResponseEntity<>(expected, HttpStatus.OK));

            List<ShasthyaKormiLinkStatusDTO> result = villageService.getShasthyaKormiLinkStatus(villageIds);

            assertEquals(expected, result);
        }
    }

    @Test
    void getShasthyaKormiLinkStatus_nullResponseBody_returnsEmptyList() {
        List<Long> villageIds = List.of(1L);

        try (MockedStatic<CommonUtil> commonUtilMock = mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");
            when(userServiceApiInterface.getShasthyaKormiLinkStatus(anyString(), anyString(), eq(villageIds)))
                    .thenReturn(new ResponseEntity<>((List<ShasthyaKormiLinkStatusDTO>) null, HttpStatus.OK));

            List<ShasthyaKormiLinkStatusDTO> result = villageService.getShasthyaKormiLinkStatus(villageIds);

            assertTrue(result.isEmpty());
        }
    }

    @Test
    void getShasthyaKormiLinkStatus_apiThrowsException_logsAndRethrows() {
        List<Long> villageIds = List.of(1L);
        RuntimeException expectedException = new RuntimeException("user-service unavailable");

        try (MockedStatic<CommonUtil> commonUtilMock = mockStatic(CommonUtil.class)) {
            commonUtilMock.when(CommonUtil::getAuthToken).thenReturn("Bearer test-token");
            commonUtilMock.when(CommonUtil::getClient).thenReturn("web");
            when(userServiceApiInterface.getShasthyaKormiLinkStatus(anyString(), anyString(), eq(villageIds)))
                    .thenThrow(expectedException);

            RuntimeException thrown = assertThrows(RuntimeException.class,
                    () -> villageService.getShasthyaKormiLinkStatus(villageIds));

            assertEquals(expectedException, thrown);
        }
    }
}
