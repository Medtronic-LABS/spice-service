package com.mdtlabs.coreplatform.adminservice.Village;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.compress.utils.IOUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountyRepository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.VillageServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.County;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubCounty;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;

/**
 * <p>
 * The VillageServiceTest class is a JUnit test class that tests the functionality of the
 * VillageService class, specifically the uploadFile method.
 * </p>
 *
 * @author Divya S
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class VillageServiceTest {

    @InjectMocks
    private VillageServiceImpl villageService;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private SubCountyRepository subCountyRepository;

    @Mock
    private HealthFacilityRepository healthFacilityRepository;

    @Mock
    private CountyRepository countyRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;


    @Test
    void testUploadVillage() throws IOException {
        //given
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTY_ID, 1L);
        map.put(AdminConstants.KEY_SUB_COUNTY_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_SUB_COUNTY_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_COUNTY_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTY_NAME, "Northern Region");
        map.put(AdminConstants.KEY_SUB_COUNTY_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(map);

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Seirra leone");
        County savedCounty = TestDataProvider.getCounty();
        savedCounty.setCountryId(country.getId());
        SubCounty savedSubCounty = TestDataProvider.getSubCounty();
        savedSubCounty.setCountryId(country.getId());
        savedSubCounty.setCountyId(savedCounty.getId());
        
        Village savedVillage = TestDataProvider.getVillage();
        savedVillage.setCountryId(country.getId());
        savedVillage.setCountyId(savedCounty.getId());
        savedVillage.setSubCountyId(savedSubCounty.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("2");
        village.setCountryId(country.getId());
        village.setCountyId(savedCounty.getId());
        village.setSubCountyId(savedSubCounty.getId());
        Organization organization = new Organization( "county","Northern Region", 1l);
        
        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(countyRepository.save(any(County.class))).thenReturn(savedCounty);
        when(subCountyRepository.save(any(SubCounty.class))).thenReturn(savedSubCounty);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        //then
        villageService.uploadFile(multipartFile);
    }

    @Test
    void testUploadVillageWithExistingVillages() throws IOException {
        //given
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTY_ID, 1L);
        map.put(AdminConstants.KEY_SUB_COUNTY_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_SUB_COUNTY_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_COUNTY_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTY_NAME, "Northern Region");
        map.put(AdminConstants.KEY_SUB_COUNTY_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(map);

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Seirra leone");
        County savedCounty = TestDataProvider.getCounty();
        savedCounty.setCountryId(country.getId());
        SubCounty savedSubCounty = TestDataProvider.getSubCounty();
        savedSubCounty.setCountryId(country.getId());
        savedSubCounty.setCountyId(savedCounty.getId());
        
        Village savedVillage = TestDataProvider.getVillage();
        savedVillage.setCountryId(country.getId());
        savedVillage.setCountyId(savedCounty.getId());
        savedVillage.setSubCountyId(savedSubCounty.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("2");
        village.setCountryId(country.getId());
        village.setCountyId(savedCounty.getId());
        village.setSubCountyId(savedSubCounty.getId());
        // village.setHealthFacility(savedHealthFacility);
        village.setId(1L);
        Organization organization = new Organization( "county","Northern Region", 1l);


        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(countyRepository.save(any(County.class))).thenReturn(savedCounty);
        when(subCountyRepository.save(any(SubCounty.class))).thenReturn(savedSubCounty);
        when(villageRepository.save(any(Village.class))).thenReturn(village);


        //then
        villageService.uploadFile(multipartFile);
        // Mockito.verify(countryRepository, atLeastOnce()).findByIsDeletedFalseAndIsActiveTrue();
    }

    @Test
    void testDownloadFile() {
        Long countryId = 1l;

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTY_ID, 1L);
        map.put(AdminConstants.KEY_SUB_COUNTY_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_SUB_COUNTY_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_COUNTY_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTY_NAME, "Northern Region");
        map.put(AdminConstants.KEY_SUB_COUNTY_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(map);

        //when
        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);

        //then
        byte[] actualFile = villageService.downloadFile(countryId);
        assertNotNull(actualFile);
    }
}
