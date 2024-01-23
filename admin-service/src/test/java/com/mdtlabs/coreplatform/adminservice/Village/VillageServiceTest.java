package com.mdtlabs.coreplatform.adminservice.Village;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.compress.utils.IOUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.HealthFacilityRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.VillageServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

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
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private HealthFacilityRepository healthFacilityRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private CountryRepository countryRepository;

    @Test
    void testUploadVillage() throws IOException {
        //given
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));
        List<Country> countries = TestDataProvider.getCountries();
        Country country = countries.getFirst();
        District savedDistrict = TestDataProvider.getDistrict();
        District newDistrict = new District("Northern Region", "2", country);
        savedDistrict.setCountry(country);
        Chiefdom newChiefdom = new Chiefdom("Bombali", "2", country, savedDistrict);
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountry(country);
        savedChiefdom.setDistrict(savedDistrict);
        HealthFacility savedHealthFacility = TestDataProvider.getHealthFacility();
        savedHealthFacility.setCountry(country);
        savedHealthFacility.setDistrict(savedDistrict);
        savedHealthFacility.setChiefdom(savedChiefdom);
        HealthFacility newHeathFacility = new HealthFacility("Afya Kijijini", "2", country, savedDistrict, savedChiefdom);
        Village savedVillage = TestDataProvider.getVillage();
        savedVillage.setCountry(country);
        savedVillage.setDistrict(savedDistrict);
        savedVillage.setChiefdom(savedChiefdom);
        savedVillage.setHealthFacility(savedHealthFacility);
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("2");
        village.setCountry(country);
        village.setDistrict(savedDistrict);
        village.setChiefdom(savedChiefdom);
        village.setHealthFacility(savedHealthFacility);

        //when
        when(countryRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(countries);
        when(districtRepository.save(newDistrict)).thenReturn(savedDistrict);
        when(chiefdomRepository.save(newChiefdom)).thenReturn(savedChiefdom);
        when(healthFacilityRepository.save(newHeathFacility)).thenReturn(savedHealthFacility);
        when(villageRepository.save(village)).thenReturn(village);
        when(villageRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(new ArrayList<>());

        //then
        villageService.uploadFile(multipartFile);
        Mockito.verify(countryRepository, atLeastOnce()).findByIsDeletedFalseAndIsActiveTrue();
    }

    @Test
    void testUploadVillageWithExistingVillages() throws IOException {
        //given
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));
        List<Country> countries = TestDataProvider.getCountries();
        Country region = countries.getFirst();
        District savedDistrict = TestDataProvider.getDistrict();
        District newDistrict = new District("Northern Region", "2", region);
        savedDistrict.setCountry(region);
        Chiefdom newChiefdom = new Chiefdom("Bombali", "2", region, savedDistrict);
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountry(region);
        savedChiefdom.setDistrict(savedDistrict);
        HealthFacility savedHealthFacility = TestDataProvider.getHealthFacility();
        savedHealthFacility.setCountry(region);
        savedHealthFacility.setDistrict(savedDistrict);
        savedHealthFacility.setChiefdom(savedChiefdom);
        HealthFacility newHeathFacility = new HealthFacility("Afya Kijijini", "2", region, savedDistrict, savedChiefdom);
        Village savedVillage = TestDataProvider.getVillage();
        savedVillage.setCountry(region);
        savedVillage.setDistrict(savedDistrict);
        savedVillage.setChiefdom(savedChiefdom);
        savedVillage.setHealthFacility(savedHealthFacility);
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("2");
        village.setCountry(region);
        village.setDistrict(savedDistrict);
        village.setChiefdom(savedChiefdom);
        village.setHealthFacility(savedHealthFacility);
        village.setId(1L);

        //when
        when(countryRepository.findAll()).thenReturn(countries);
        when(districtRepository.save(newDistrict)).thenReturn(savedDistrict);
        when(chiefdomRepository.save(newChiefdom)).thenReturn(savedChiefdom);
        when(healthFacilityRepository.save(newHeathFacility)).thenReturn(savedHealthFacility);
        when(villageRepository.save(village)).thenReturn(village);
        when(villageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(savedVillage);
        when(villageRepository.findAll()).thenReturn(List.of(savedVillage));

        //then
        villageService.uploadFile(multipartFile);
        Mockito.verify(countryRepository, atLeastOnce()).findByIsDeletedFalseAndIsActiveTrue();
    }

    @Test
    void testDownloadFile() {
        Village village = TestDataProvider.getVillage();
        village.setCountry(TestDataProvider.getCountry());
        village.setDistrict(TestDataProvider.getDistrict());
        village.setHealthFacility(TestDataProvider.getHealthFacility());
        village.setChiefdom(TestDataProvider.getChiefdom());
        List<Village> villages = List.of(village);

        //when
        when(villageRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(villages);

        //then
        byte[] actualFile = villageService.downloadFile();
        assertNotNull(actualFile);
    }
}
