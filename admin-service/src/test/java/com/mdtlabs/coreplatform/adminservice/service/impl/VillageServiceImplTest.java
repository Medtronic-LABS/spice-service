package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.argThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import org.springframework.data.redis.core.RedisTemplate;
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

    @InjectMocks
    private VillageServiceImpl villageService;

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
        Class<?> requestClass = null;
        for (Class<?> declaredClass : VillageServiceImpl.class.getDeclaredClasses()) {
            if ("HandleVillageRequest".equals(declaredClass.getSimpleName())) {
                requestClass = declaredClass;
                break;
            }
        }
        Constructor<?> constructor = requestClass.getDeclaredConstructor(
                String.class, String.class, String.class, String.class,
                Long.class, Long.class, Long.class, Map.class, boolean.class);
        constructor.setAccessible(true);
        return constructor.newInstance(districtName, chiefdomName, villageName, villageCode,
                countryId, districtId, chiefdomId, chiefdomVillage, isCommunity);
    }

    private Method handleVillageMethod() throws NoSuchMethodException {
        for (Class<?> declaredClass : VillageServiceImpl.class.getDeclaredClasses()) {
            if ("HandleVillageRequest".equals(declaredClass.getSimpleName())) {
                Method method = VillageServiceImpl.class.getDeclaredMethod("handleVillage", declaredClass);
                method.setAccessible(true);
                return method;
            }
        }
        throw new NoSuchMethodException("handleVillage(HandleVillageRequest)");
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
        Long result = (Long) method.invoke(villageService, request);

        assertEquals(500L, result);
        verify(villageRepository, never()).save(any(Village.class));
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
        Long result = (Long) method.invoke(villageService, request);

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
        Long result = (Long) method.invoke(villageService, request);

        assertEquals(700L, result);
        verify(villageRepository).save(any(Village.class));
    }

    // --------- handleSubVillage (private) ---------

    @Test
    void handleSubVillage_emptySubVillageName_returnsWithoutSaving() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        method.invoke(villageService, "Village1", "", "V001", 100L, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_nullVillageId_returnsWithoutSaving() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        method.invoke(villageService, "Village1", "SubVillage1", "V001", null, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_duplicateName_returnsWithoutSaving() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        Long villageId = 100L;
        SubVillage existing = new SubVillage();
        existing.setName("ExistingSub");
        when(subVillageRepository.getSubVillagesByVillageId(villageId, null))
                .thenReturn(List.of(existing));

        method.invoke(villageService, "Village1", "ExistingSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_duplicateCodeSameName_returnsWithoutSaving() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        Long villageId = 100L;
        SubVillage existing = new SubVillage();
        existing.setName("NewSub");
        existing.setCode("V001");
        when(subVillageRepository.getSubVillagesByVillageId(villageId, null))
                .thenReturn(List.of(existing));

        method.invoke(villageService, "Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void handleSubVillage_duplicateCodeDifferentName_assignsSuffixAndSaves() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        Long villageId = 100L;
        SubVillage existing = new SubVillage();
        existing.setName("Other");
        existing.setCode("V001");
        when(subVillageRepository.getSubVillagesByVillageId(villageId, null))
                .thenReturn(List.of(existing));
        when(subVillageService.isValidSubVillageCode("V001-01")).thenReturn(true);
        when(subVillageRepository.save(any(SubVillage.class))).thenAnswer(i -> i.getArgument(0));

        method.invoke(villageService, "Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository, times(1)).save(any(SubVillage.class));
        // Resolved code should be V001-01 when same code exists with different name
        verify(subVillageRepository).save(argThat(sv ->
                "NewSub".equals(sv.getName()) && "V001-01".equals(sv.getCode())));
    }

    @Test
    void handleSubVillage_resolvedSuffixIncrementsWhenMultipleExist() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        Long villageId = 100L;
        SubVillage existing1 = new SubVillage();
        existing1.setName("Other1");
        existing1.setCode("V001");
        SubVillage existing2 = new SubVillage();
        existing2.setName("Other2");
        existing2.setCode("V001-01");
        when(subVillageRepository.getSubVillagesByVillageId(villageId, null))
                .thenReturn(List.of(existing1, existing2));
        when(subVillageService.isValidSubVillageCode("V001-02")).thenReturn(true);
        when(subVillageRepository.save(any(SubVillage.class))).thenAnswer(i -> i.getArgument(0));

        method.invoke(villageService, "Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository).save(argThat(sv ->
                "V001-02".equals(sv.getCode())));
    }

    @Test
    void handleSubVillage_validInput_generatesCodeAndSaves() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        Long villageId = 100L;
        when(subVillageRepository.getSubVillagesByVillageId(villageId, null))
                .thenReturn(List.of());
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageRepository.save(any(SubVillage.class))).thenAnswer(i -> i.getArgument(0));

        method.invoke(villageService, "Village1", "NewSub", "V001", villageId, 1L, 10L, 50L);

        verify(subVillageRepository).save(argThat(sv -> "V001".equals(sv.getCode()) && "NewSub".equals(sv.getName())));
    }

    @Test
    void handleSubVillage_blankCode_generatesCodeAndSaves() throws Exception {
        Method method = VillageServiceImpl.class.getDeclaredMethod("handleSubVillage",
                String.class, String.class, String.class, Long.class, Long.class, Long.class, Long.class);
        method.setAccessible(true);

        Long villageId = 100L;
        when(subVillageRepository.getSubVillagesByVillageId(villageId, null))
                .thenReturn(List.of());
        when(subVillageService.generateSubVillageCode(villageId)).thenReturn("V001");
        when(subVillageRepository.save(any(SubVillage.class))).thenAnswer(i -> i.getArgument(0));

        method.invoke(villageService, "Village1", "NewSub", "", villageId, 1L, 10L, 50L);

        verify(subVillageService).generateSubVillageCode(villageId);
        verify(subVillageRepository).save(any(SubVillage.class));
    }
}
