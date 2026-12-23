package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Phase 3 unit tests: Division in upload header labels and download row structure.
 */
@ExtendWith(MockitoExtension.class)
class VillageServiceImplDivisionTest {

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
    private RedisTemplate<String, Map<Long, java.util.List<Long>>> redisTemplate;
    @Mock
    private CountryService countryService;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Test
    void buildHeaderLabelsFromDisplayValues_includesDivisionKeysForCommunity() throws Exception {
        VillageServiceImpl service = new VillageServiceImpl(chiefdomRepository, countryRepository, districtRepository,
                divisionRepository, organizationRepository, subVillageRepository, villageRepository, subVillageService,
                redisTemplate, countryService, stringRedisTemplate, userServiceApiInterface, null, null);
        Method method = VillageServiceImpl.class.getDeclaredMethod("buildHeaderLabelsFromDisplayValues", Map.class, boolean.class);
        method.setAccessible(true);

        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put(AdminConstants.DISPLAY_KEY_REGION, Map.of("s", "Country", "code", "Country code"));
        displayValues.put(AdminConstants.DISPLAY_KEY_DIVISION, Map.of("s", "Division", "code", "Division code"));
        displayValues.put(AdminConstants.DISPLAY_KEY_DISTRICT, Map.of("s", "District", "code", "District code"));
        displayValues.put(AdminConstants.DISPLAY_KEY_CHIEFDOM, Map.of("s", "Upazila", "code", "Upazila code"));
        displayValues.put(AdminConstants.DISPLAY_KEY_VILLAGE, Map.of("s", "Union", "code", "Union code"));
        displayValues.put(AdminConstants.DISPLAY_KEY_SUB_VILLAGE, Map.of("s", "Village", "code", "Village code"));

        @SuppressWarnings("unchecked")
        Map<String, String> result = (Map<String, String>) method.invoke(service, displayValues, true);

        assertNotNull(result);
        assertTrue(result.containsKey(AdminConstants.KEY_HEADER_DIVISION), "Header labels should contain division key");
        assertTrue(result.containsKey(AdminConstants.KEY_HEADER_DIVISION_CODE), "Header labels should contain divisionCode key");
        assertEquals("division", result.get(AdminConstants.KEY_HEADER_DIVISION));
        assertEquals("division code", result.get(AdminConstants.KEY_HEADER_DIVISION_CODE));
    }

    @Test
    void adminConstants_hasDivisionKeysForUploadAndDownload() {
        assertNotNull(AdminConstants.DISPLAY_KEY_DIVISION);
        assertNotNull(AdminConstants.KEY_HEADER_DIVISION);
        assertNotNull(AdminConstants.KEY_HEADER_DIVISION_CODE);
        assertNotNull(AdminConstants.KEY_DIVISION_ID);
    }
}
