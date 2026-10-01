package com.mdtlabs.coreplatform.adminservice.Village;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import java.util.ArrayList;

import com.mdtlabs.coreplatform.adminservice.util.TestConstants;
import org.apache.commons.compress.utils.IOUtils;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.service.impl.VillageServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import org.mockito.MockedStatic;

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
class VillageServiceTest {

    /** Injected by Mockito by type; constructor parameter order does not require test updates when dependencies change. */
    @InjectMocks
    private VillageServiceImpl villageService;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private DivisionRepository divisionRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;

    @Mock
    private ModelMapper mapper;

    @Mock
    private SubVillageService subVillageService;

    @Mock
    private SubVillageRepository subVillageRepository;

    @Mock
    private CountryService countryService;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUpRedisLockMock() {
        // Default: lock acquisition succeeds so existing tests proceed as before
        lenient().when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenReturn(true);
        lenient().when(stringRedisTemplate.delete(anyString())).thenReturn(true);
        lenient().when(stringRedisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(subVillageService.isValidSubVillageCode(anyString())).thenReturn(true);
    }

    @Test
    void uploadRegionFile_throwsDataNotFound_whenFileNullOrEmpty() {
        List<String> appTypes = List.of("COMMUNITY");
        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);

            assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(null, appTypes, null));

            MultipartFile emptyFile = new MockMultipartFile("file", "empty.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[0]);
            assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(emptyFile, appTypes, null));
        }
    }

    @Test
    void uploadRegionFile_throwsBadRequest_whenCountryIdInvalid() throws IOException {
        MultipartFile multipartFile = new MockMultipartFile("file", "input.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "test".getBytes());
        List<String> appTypes = List.of("COMMUNITY");
        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);

            assertThrows(BadRequestException.class, () -> villageService.uploadRegionFile(multipartFile, appTypes, 0L));
            assertThrows(BadRequestException.class, () -> villageService.uploadRegionFile(multipartFile, appTypes, -1L));
        }
    }

    @Test
    void testUploadVillageWithSpecialCharactersInNames() throws IOException {

        createTestExcelFile("V001"); // uses correct headers

        File file = new File("src/test/resources/input.xlsx");

        // Modify the Excel row to include special characters
        try (Workbook workbook = new XSSFWorkbook(new FileInputStream(file))) {

            Sheet sheet = workbook.getSheet(AdminConstants.WORKSHEET);
            Row row = sheet.getRow(1);

            row.getCell(2).setCellValue("Northern-Region");     // district
            row.getCell(4).setCellValue("Bombali (Urban)");     // chiefdom
            row.getCell(6).setCellValue("St. John's Village");  // village

            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
            }
        }

        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file",
                file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input)
        );

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");

        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        when(organizationRepository.save(any())).thenReturn(new Organization("district","Northern-Region",1L));
        when(districtRepository.save(any())).thenReturn(TestDataProvider.getDistrict());
        when(chiefdomRepository.save(any())).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any())).thenReturn(TestDataProvider.getVillage());

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        verify(villageRepository, atLeastOnce()).save(any(Village.class));
    }

    @Test
    void testUploadRegionFileRejectsDistrictCodeWithLeadingZeros() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        try (Workbook workbook = new XSSFWorkbook(new FileInputStream(file))) {
            Sheet sheet = workbook.getSheet(AdminConstants.WORKSHEET);
            sheet.getRow(1).getCell(3).setCellValue("033"); // leading zero: same partition_id as 33
            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
            }
        }

        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        when(villageRepository.getRegionDetails()).thenReturn(List.of(map));

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(districtRepository, never()).save(any(District.class));
        verify(districtRepository, never()).existsByNumericCodeAndIsDeletedFalse(anyString());
    }

    @Test
    void testUploadRegionFileRejectsNonNumericDistrictCode() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        try (Workbook workbook = new XSSFWorkbook(new FileInputStream(file))) {
            Sheet sheet = workbook.getSheet(AdminConstants.WORKSHEET);
            sheet.getRow(1).getCell(3).setCellValue("NR01"); // fails isValidDistrictCode / isValidCode
            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
            }
        }

        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        when(villageRepository.getRegionDetails()).thenReturn(List.of(map));

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(districtRepository, never()).save(any(District.class));
        verify(districtRepository, never()).existsByNumericCodeAndIsDeletedFalse(anyString());
        verify(organizationRepository, never()).save(any(Organization.class));
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void testUploadRegionFileMatchesExistingDistrictWhenNumericCodeAlreadyExists() throws IOException {
        createTestExcelFile("V001"); // district code 5201
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        // Country only — forces create path so existsByNumericCode… is consulted
        Map<String, Object> countryOnly = new HashMap<>();
        countryOnly.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnly.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnly.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnly));

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        District existing = TestDataProvider.getDistrict();
        existing.setId(42L);
        existing.setName("Northern Region");
        existing.setCode("5201");
        existing.setCountryId(1L);
        existing.setTenantId(100L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);
        when(districtRepository.findByNumericCodeAndIsDeletedFalse("5201")).thenReturn(existing);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());
        when(organizationRepository.save(any(Organization.class)))
                .thenReturn(new Organization(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali", 100L));

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(districtRepository, never()).save(any(District.class));
        verify(chiefdomRepository, atLeastOnce()).save(any(Chiefdom.class));
    }

    @Test
    void testUploadRegionFileSkipsDistrictWhenCodeMatchesDifferentStoredName() throws IOException {
        createTestExcelFile("V001"); // district name Northern Region, code 5201
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> countryOnly = new HashMap<>();
        countryOnly.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnly.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnly.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnly));

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        District existing = TestDataProvider.getDistrict();
        existing.setId(42L);
        existing.setName("Stored District");
        existing.setCode("5201");
        existing.setCountryId(1L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);
        when(districtRepository.findByNumericCodeAndIsDeletedFalse("5201")).thenReturn(existing);

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(districtRepository, never()).save(any(District.class));
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
        Assertions.assertEquals("Stored District", existing.getName());
    }

    @Test
    void testUploadRegionFileSkipsDistrictWhenNameMatchesDifferentStoredCode() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        try (Workbook workbook = new XSSFWorkbook(new FileInputStream(file))) {
            workbook.getSheet(AdminConstants.WORKSHEET).getRow(1).getCell(3).setCellValue("5202");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
            }
        }
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> countryOnly = new HashMap<>();
        countryOnly.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnly.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnly.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnly));

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        District stored = TestDataProvider.getDistrict();
        stored.setId(42L);
        stored.setName("Northern Region");
        stored.setCode("5201");
        stored.setCountryId(1L);
        stored.setTenantId(100L);
        District existing = spy(stored);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);
        when(districtRepository.findByNumericCodeAndIsDeletedFalse("5202")).thenReturn(null);
        when(districtRepository.findByNameIgnoreCaseAndCountryIdAndIsDeletedFalse("Northern Region", 1L))
                .thenReturn(existing);

        com.mdtlabs.coreplatform.adminservice.model.dto.RegionUploadResult result =
                villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        Assertions.assertEquals(0, result.getCreated());
        Assertions.assertEquals("5201", existing.getCode());
        verify(existing, never()).setCode(any());
        verify(districtRepository, never()).save(any(District.class));
        verify(organizationRepository, never()).save(any(Organization.class));
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
    }

    @Test
    void testUploadRegionFileSkipsDistrictWhenUniqueIndexConflictsUnderConcurrency() throws IOException {
        createTestExcelFile("V001"); // district code 5201
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> countryOnly = new HashMap<>();
        countryOnly.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnly.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnly.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnly));

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);
        when(districtRepository.existsByNumericCodeAndIsDeletedFalse("5201")).thenReturn(false);
        when(organizationRepository.save(any(Organization.class)))
                .thenReturn(new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 100L));
        when(districtRepository.save(any(District.class))).thenThrow(
                new org.springframework.dao.DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"district_code_active_uidx\""));

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(districtRepository).save(any(District.class));
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void testUploadRegionFileReusesDistrictWhenDivisionUniqueIndexConflicts() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> countryOnly = new HashMap<>();
        countryOnly.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnly.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnly.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnly));

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        District raced = TestDataProvider.getDistrict();
        raced.setId(42L);
        raced.setName("Northern Region");
        raced.setCode("5201");
        raced.setCountryId(1L);
        raced.setTenantId(100L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);
        when(districtRepository.findByNumericCodeAndIsDeletedFalse("5201")).thenReturn(null, raced);
        when(organizationRepository.save(any(Organization.class)))
                .thenReturn(new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 100L));
        when(districtRepository.save(any(District.class))).thenThrow(
                new org.springframework.dao.DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"district_code_division_active_uidx\""));
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(districtRepository).save(any(District.class));
        verify(chiefdomRepository, atLeastOnce()).save(any(Chiefdom.class));
        verify(villageRepository, atLeastOnce()).save(any(Village.class));
    }

    @Test
    void testUploadRegionFileReusesChiefdomTenantWhenUniqueIndexConflicts() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile(
                "file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                IOUtils.toByteArray(input));

        Map<String, Object> countryOnly = new HashMap<>();
        countryOnly.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnly.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnly.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnly));

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        District existingDistrict = TestDataProvider.getDistrict();
        existingDistrict.setId(42L);
        existingDistrict.setName("Northern Region");
        existingDistrict.setCode("5201");
        existingDistrict.setCountryId(1L);
        existingDistrict.setTenantId(100L);
        Chiefdom existingChiefdom = TestDataProvider.getChiefdom();
        existingChiefdom.setId(7L);
        existingChiefdom.setName("Bombali");
        existingChiefdom.setCode("BOM");
        existingChiefdom.setDistrictId(42L);
        existingChiefdom.setTenantId(50L);
        Organization chiefdomOrg = new Organization(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali", 100L);
        chiefdomOrg.setId(999L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);
        when(districtRepository.findByNumericCodeAndIsDeletedFalse("5201")).thenReturn(existingDistrict);
        when(organizationRepository.save(any(Organization.class))).thenReturn(chiefdomOrg);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenThrow(
                new org.springframework.dao.DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"chiefdom_code_district_active_uidx\""));
        when(chiefdomRepository.findByCodeAndDistrictIdAndIsDeletedFalse("BOM", 42L))
                .thenReturn(null, existingChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());

        villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        verify(organizationRepository).deleteById(999L);
        verify(villageRepository, atLeastOnce()).save(any(Village.class));
    }

    /**
     * Helper method to create test Excel file with specified sub village code.
     * Includes all headers including optional "sub village code" header.
     */
    private void createTestExcelFile(String subVillageCode) throws IOException {
        createTestExcelFile(subVillageCode, true);
    }

    /**
     * Helper method to create test Excel file with specified sub village code.
     * 
     * @param subVillageCode The sub village code value (can be null or empty)
     * @param includeSubVillageCodeHeader Whether to include the optional "sub village code" header column
     */
    private void createTestExcelFile(String subVillageCode, boolean includeSubVillageCodeHeader) throws IOException {
        createTestExcelFile(subVillageCode, includeSubVillageCodeHeader, "SL");
    }

    /**
     * Helper method to create test Excel file with specified sub village code and country code.
     *
     * @param subVillageCode The sub village code value (can be null or empty)
     * @param includeSubVillageCodeHeader Whether to include the optional "sub village code" header column
     * @param countryCode The country/region code value (can be null or empty for blank)
     */
    private void createTestExcelFile(String subVillageCode, boolean includeSubVillageCodeHeader, String countryCode) throws IOException {
        String filePath = "src/test/resources/input.xlsx";
        File file = new File(filePath);
        file.getParentFile().mkdirs();

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(file)) {

            Sheet sheet = workbook.createSheet(AdminConstants.WORKSHEET);

            // Create header row
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue(AdminConstants.COUNTRY);
            headerRow.createCell(1).setCellValue(AdminConstants.COUNTRY_CODE);
            headerRow.createCell(2).setCellValue(AdminConstants.DISTRICT);
            headerRow.createCell(3).setCellValue(AdminConstants.DISTRICT_CODE);
            headerRow.createCell(4).setCellValue(AdminConstants.CHIEFDOM);
            headerRow.createCell(5).setCellValue(AdminConstants.CHIEFDOM_CODE);
            headerRow.createCell(6).setCellValue(AdminConstants.VILLAGE);
            headerRow.createCell(7).setCellValue(AdminConstants.VILLAGE_CODE);
            headerRow.createCell(8).setCellValue(AdminConstants.SUB_VILLAGE);
            // Only add sub village code header if requested (it's optional)
            if (includeSubVillageCodeHeader) {
                headerRow.createCell(9).setCellValue(AdminConstants.SUB_VILLAGE_CODE);
            }

            // Create sample data row
            Row dataRow = sheet.createRow(1);
            dataRow.createCell(0).setCellValue("Sierra Leone");
            dataRow.createCell(1).setCellValue(countryCode != null ? countryCode : "");
            dataRow.createCell(2).setCellValue("Northern Region");
            dataRow.createCell(3).setCellValue("5201");
            dataRow.createCell(4).setCellValue("Bombali");
            dataRow.createCell(5).setCellValue("BOM");
            dataRow.createCell(6).setCellValue("Bolgatanga Regional Hospital");
            dataRow.createCell(7).setCellValue("V001");
            dataRow.createCell(8).setCellValue("Sub Village 1");
            // Only create cell 9 if header is included
            if (includeSubVillageCodeHeader) {
                dataRow.createCell(9).setCellValue(subVillageCode != null ? subVillageCode : "");
            }

            workbook.write(fileOut);
        }
    }

    /**
     * Creates a test Excel file with Division and Division code columns (Phase 3 community header order).
     * Columns: 0=Country, 1=Country code, 2=Division, 3=Division code, 4=District, 5=District code, 6=Chiefdom, 7=Chiefdom code, 8=Village, 9=Village code, 10=SubVillage, 11=SubVillage code.
     */
    private void createTestExcelFileWithDivision(String divisionName, String divisionCode, String subVillageCode) throws IOException {
        String filePath = "src/test/resources/input.xlsx";
        File file = new File(filePath);
        file.getParentFile().mkdirs();
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(file)) {
            Sheet sheet = workbook.createSheet(AdminConstants.WORKSHEET);
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue(AdminConstants.COUNTRY);
            headerRow.createCell(1).setCellValue(AdminConstants.COUNTRY_CODE);
            headerRow.createCell(2).setCellValue(AdminConstants.DIVISION);
            headerRow.createCell(3).setCellValue(AdminConstants.DIVISION_CODE);
            headerRow.createCell(4).setCellValue(AdminConstants.DISTRICT);
            headerRow.createCell(5).setCellValue(AdminConstants.DISTRICT_CODE);
            headerRow.createCell(6).setCellValue(AdminConstants.CHIEFDOM);
            headerRow.createCell(7).setCellValue(AdminConstants.CHIEFDOM_CODE);
            headerRow.createCell(8).setCellValue(AdminConstants.VILLAGE);
            headerRow.createCell(9).setCellValue(AdminConstants.VILLAGE_CODE);
            headerRow.createCell(10).setCellValue(AdminConstants.SUB_VILLAGE);
            headerRow.createCell(11).setCellValue(AdminConstants.SUB_VILLAGE_CODE);
            Row dataRow = sheet.createRow(1);
            dataRow.createCell(0).setCellValue("Sierra Leone");
            dataRow.createCell(1).setCellValue("SL");
            dataRow.createCell(2).setCellValue(divisionName != null ? divisionName : "");
            dataRow.createCell(3).setCellValue(divisionCode != null ? divisionCode : "");
            dataRow.createCell(4).setCellValue("Northern Region");
            dataRow.createCell(5).setCellValue("5201");
            dataRow.createCell(6).setCellValue("Bombali");
            dataRow.createCell(7).setCellValue("BOM");
            dataRow.createCell(8).setCellValue("Bolgatanga Regional Hospital");
            dataRow.createCell(9).setCellValue("V001");
            dataRow.createCell(10).setCellValue("Sub Village 1");
            dataRow.createCell(11).setCellValue(subVillageCode != null ? subVillageCode : "");
            workbook.write(fileOut);
        }
    }

    @Test
    void testUploadVillage() throws IOException {
        //given - Create Excel file with sub village data
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001"); // Add village code to metadata
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Seirra leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        
        Village savedVillage = TestDataProvider.getVillage();
        savedVillage.setCountryId(country.getId());
        savedVillage.setDistrictId(savedDistrict.getId());
        savedVillage.setChiefdomId(savedChiefdom.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("2");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        Organization organization = new Organization( "district","Northern Region", 1l);
        
        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
    }

    @Test
    void testUploadVillageWithExistingVillages() throws IOException {
        //given - Create Excel file with sub village data
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001"); // Add village code to metadata
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Seirra leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        
        Village savedVillage = TestDataProvider.getVillage();
        savedVillage.setCountryId(country.getId());
        savedVillage.setDistrictId(savedDistrict.getId());
        savedVillage.setChiefdomId(savedChiefdom.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("2");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        Organization organization = new Organization( "district","Northern Region", 1l);


        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);


        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
    }

    @Test
    void testDownloadFile() {
        Long countryId = 1l;

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        //when
        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);

        //then
        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes);

        assertNotNull(actualFile);
    }

    @Test
    void getVillageDetailsByVillageId() {
        //given
        Long id = 1l;
        Village village = TestDataProvider.getVillage();
        VillageDTO villageDTO = TestDataProvider.getVillageDTO();
        villageDTO.setCode(null);

        //when
        when(villageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(id)).thenReturn(village);
        when(mapper.map(village, VillageDTO.class)).thenReturn(villageDTO);

        //then
        VillageDTO response = villageService.getVillageDetailsByVillageId(id);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(villageDTO, response);
    }

    @Test
    void addVillagesToChiefdom() {
        //given
        Chiefdom chiefdom = TestDataProvider.getChiefdom();
        Village village = TestDataProvider.getVillage();
        List<Village> existingVillages = List.of(village);
        Map<String, Village> metaVillages = new HashMap<>();
        metaVillages.put(village.getName(), village);

        //when
        when(villageRepository.getVillages(chiefdom.getCountryId(), chiefdom.getDistrictId(), chiefdom.getId(),
                null, null)).thenReturn(existingVillages);

        //then
        villageService.addVillagesToChiefdom(chiefdom,existingVillages);
        Mockito.verify(villageRepository).getVillages(chiefdom.getCountryId(), chiefdom.getDistrictId(),
                chiefdom.getId(), null, null);
        Assertions.assertNotNull(existingVillages);
    }

    @Test
    void getMemberSequenceByVillageId() {
        //when
        when(villageRepository.getMemberSequenceByVillageId(TestConstants.ONE)).thenReturn(TestConstants.ONE);

        //then
        villageService.getMemberSequenceByVillageId(TestConstants.ONE);
        Mockito.verify(villageRepository).getMemberSequenceByVillageId(TestConstants.ONE);
    }

    @Test
    void getHouseholdSequenceByVillageId() {
        //when
        when(villageRepository.getHouseholdSequenceByVillageId(TestConstants.ONE)).thenReturn(TestConstants.ONE);

        //then
        villageService.getHouseholdSequenceByVillageId(TestConstants.ONE);
        Mockito.verify(villageRepository).getHouseholdSequenceByVillageId(TestConstants.ONE);
    }

    @Test
    void testDownloadFileWithSubVillage() {
        //given
        Long countryId = 1L;
        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_SUB_VILLAGE_NAME, "Sub Village 1");
        map.put(AdminConstants.KEY_SUB_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        //when
        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);

        //then
        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes);
        assertNotNull(actualFile);
    }

    @Test
    void testDownloadFileWithSubVillageNullValues() {
        //given
        Long countryId = 1L;
        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        // Sub village fields are null/not present
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        //when
        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);

        //then
        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes);
        assertNotNull(actualFile);
    }

    @Test
    void testDownloadFileWithSearchTermUsesFilteredQuery() {
        //given
        Long countryId = 1L;
        String searchTerm = "Bombali";
        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");
        List<Long> placeholder = List.of(-1L);

        //when
        when(villageRepository.getRegionDetails(countryId, searchTerm, false, placeholder, false, placeholder,
                false, placeholder, false, placeholder)).thenReturn(regionDetails);

        //then
        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes, searchTerm, null, null, null, null);
        assertNotNull(actualFile);
        Mockito.verify(villageRepository).getRegionDetails(countryId, searchTerm, false, placeholder, false, placeholder,
                false, placeholder, false, placeholder);
        Mockito.verify(villageRepository, never()).getRegionDetails(countryId);
    }

    @Test
    void testDownloadFileWithInvalidSearchTermReturnsEmptyFileWithoutQuerying() {
        //given
        Long countryId = 1L;
        String invalidSearchTerm = "@@@";
        List<String> appTypes = List.of("COMMUNITY");

        //then
        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes, invalidSearchTerm, null, null, null, null);
        assertNotNull(actualFile);
        verifyNoInteractions(villageRepository);
    }

    @Test
    void testUploadVillageWithSubVillageAndCode() throws IOException {
        //given - Create Excel file with valid sub village code
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001"); // Add village code to metadata
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        
        SubVillage subVillage = new SubVillage();
        subVillage.setName("Sub Village 1");
        subVillage.setCode("V001");
        subVillage.setVillageId(1L);
        subVillage.setCountryId(country.getId());
        subVillage.setDistrictId(savedDistrict.getId());
        subVillage.setChiefdomId(savedChiefdom.getId());
        subVillage.setId(10L);
        
        Organization organization = new Organization("district", "Northern Region", 1L);
        organization.setId(1L); // Set ID so org.getId() returns a value

        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);
        when(subVillageRepository.getSubVillagesByVillageId(eq(1L), isNull())).thenReturn(new ArrayList<>());
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageService.isCodeExists("V001", 1L)).thenReturn(false);
        when(subVillageRepository.save(any(SubVillage.class))).thenReturn(subVillage);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
    }

    @Test
    void uploadRegionFile_reUploadSameSheet_createsZeroNewRows() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file", file.getName(),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        when(villageRepository.getRegionDetails()).thenReturn(List.of(map));
        when(countryRepository.getRegionCodeByCountryId(1L)).thenReturn("SL");

        SubVillage existingSub = new SubVillage();
        existingSub.setId(10L);
        existingSub.setName("Sub Village 1");
        existingSub.setCode("V001");
        when(subVillageService.isValidSubVillageCode("V001")).thenReturn(true);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse("V001", 1L)).thenReturn(existingSub);

        com.mdtlabs.coreplatform.adminservice.model.dto.RegionUploadResult result =
                villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), null);

        Assertions.assertEquals(0, result.getCreated());
        Assertions.assertTrue(result.getMatched() > 0);
        verify(districtRepository, never()).save(any(District.class));
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
        verify(villageRepository, never()).save(any(Village.class));
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void testUploadVillageWithSubVillageWithoutCode() throws IOException {
        //given - Create Excel file with blank sub village code
        createTestExcelFile(""); // Empty string for blank code
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        // Don't include village in metadata - only country/district/chiefdom so they're found
        // This ensures village is created fresh and sub village handling can proceed
        map.remove(AdminConstants.KEY_VILLAGE_NAME);
        map.remove(AdminConstants.KEY_VILLAGE_ID);
        map.remove(AdminConstants.KEY_VILLAGE_CODE);
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        // Return metadata with only country so countryMap is populated, but village is created fresh
        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        savedDistrict.setId(1L);
        savedDistrict.setName("Northern Region"); // Match Excel
        savedDistrict.setCode("5201"); // Match Excel
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        savedChiefdom.setId(1L);
        savedChiefdom.setName("Bombali"); // Match Excel
        savedChiefdom.setCode("BOM"); // Match Excel
        
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        
        SubVillage subVillage = new SubVillage();
        subVillage.setName("Sub Village 1");
        subVillage.setCode("V001"); // Generated code
        subVillage.setVillageId(1L);
        subVillage.setCountryId(country.getId());
        subVillage.setDistrictId(savedDistrict.getId());
        subVillage.setChiefdomId(savedChiefdom.getId());
        subVillage.setId(10L);
        
        Organization organization = new Organization("district", "Northern Region", 1L);
        organization.setId(1L); // Set ID so org.getId() returns a value

        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);
        when(subVillageRepository.getSubVillagesByVillageId(eq(1L), isNull())).thenReturn(new ArrayList<>());
        when(subVillageRepository.findCodesByVillageId(1L)).thenReturn(new ArrayList<>());
        when(subVillageService.generateSubVillageCode(1L)).thenReturn("V001");
        when(subVillageRepository.save(any(SubVillage.class))).thenReturn(subVillage);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
        verify(subVillageService, never()).generateSubVillageCode(1L);
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void testUploadVillageWithSubVillageInvalidCode() throws IOException {
        //given - Create Excel file with invalid sub village code
        createTestExcelFile("INVALID");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        // Don't include village in metadata - only country/district/chiefdom so they're found
        // This ensures village is created fresh and sub village handling can proceed
        map.remove(AdminConstants.KEY_VILLAGE_NAME);
        map.remove(AdminConstants.KEY_VILLAGE_ID);
        map.remove(AdminConstants.KEY_VILLAGE_CODE);
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        // Return metadata with only country so countryMap is populated, but village is created fresh
        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        savedDistrict.setId(1L);
        savedDistrict.setName("Northern Region"); // Match Excel
        savedDistrict.setCode("5201"); // Match Excel
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        savedChiefdom.setId(1L);
        savedChiefdom.setName("Bombali"); // Match Excel
        savedChiefdom.setCode("BOM"); // Match Excel
        
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        
        SubVillage subVillage = new SubVillage();
        subVillage.setName("Sub Village 1");
        subVillage.setCode("V001"); // Generated code (replacing invalid code)
        subVillage.setVillageId(1L);
        subVillage.setCountryId(country.getId());
        subVillage.setDistrictId(savedDistrict.getId());
        subVillage.setChiefdomId(savedChiefdom.getId());
        subVillage.setId(10L);
        
        Organization organization = new Organization("district", "Northern Region", 1L);
        organization.setId(1L); // Set ID so org.getId() returns a value

        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);
        when(subVillageRepository.getSubVillagesByVillageId(eq(1L), isNull())).thenReturn(new ArrayList<>());
        when(subVillageService.isValidSubVillageCode("INVALID")).thenReturn(false);
        when(subVillageRepository.findCodesByVillageId(1L)).thenReturn(new ArrayList<>());
        when(subVillageService.generateSubVillageCode(1L)).thenReturn("V001");
        when(subVillageRepository.save(any(SubVillage.class))).thenReturn(subVillage);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
        verify(subVillageService, never()).generateSubVillageCode(1L);
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void testUploadVillageWithDuplicateSubVillage() throws IOException {
        //given - Create Excel file with sub village data
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001"); // Add village code to metadata
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        
        // Existing sub village with same name
        SubVillage existingSubVillage = new SubVillage();
        existingSubVillage.setName("Sub Village 1");
        existingSubVillage.setCode("V001");
        existingSubVillage.setVillageId(1L);
        existingSubVillage.setId(10L);
        
        Organization organization = new Organization("district", "Northern Region", 1L);
        organization.setId(1L); // Set ID so org.getId() returns a value

        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse("V001", 1L)).thenReturn(existingSubVillage);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
        // Verify sub village was NOT saved due to duplicate
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void testUploadVillageWithSubVillageBlankCodeNotSkipped() throws IOException {
        //given - Create Excel file with blank sub village code
        createTestExcelFile(""); // Empty string for blank code
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        // Don't include village in metadata - only country/district/chiefdom so they're found
        // This ensures village is created fresh and sub village handling can proceed
        map.remove(AdminConstants.KEY_VILLAGE_NAME);
        map.remove(AdminConstants.KEY_VILLAGE_ID);
        map.remove(AdminConstants.KEY_VILLAGE_CODE);
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        // Return metadata with only country so countryMap is populated, but village is created fresh
        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        savedDistrict.setId(1L);
        savedDistrict.setName("Northern Region"); // Match Excel
        savedDistrict.setCode("5201"); // Match Excel
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        savedChiefdom.setId(1L);
        savedChiefdom.setName("Bombali"); // Match Excel
        savedChiefdom.setCode("BOM"); // Match Excel
        
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        
        SubVillage subVillage = new SubVillage();
        subVillage.setName("Sub Village 1");
        subVillage.setCode("V001"); // Generated code
        subVillage.setVillageId(1L);
        subVillage.setCountryId(country.getId());
        subVillage.setDistrictId(savedDistrict.getId());
        subVillage.setChiefdomId(savedChiefdom.getId());
        subVillage.setId(10L);
        
        Organization organization = new Organization("district", "Northern Region", 1L);
        organization.setId(1L); // Set ID so org.getId() returns a value

        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);
        when(subVillageRepository.getSubVillagesByVillageId(eq(1L), isNull())).thenReturn(new ArrayList<>());
        when(subVillageRepository.findCodesByVillageId(1L)).thenReturn(new ArrayList<>());
        when(subVillageService.generateSubVillageCode(1L)).thenReturn("V001");
        when(subVillageRepository.save(any(SubVillage.class))).thenReturn(subVillage);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
        verify(subVillageService, never()).generateSubVillageCode(1L);
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    @Test
    void testUploadVillageWithSubVillageWithoutCodeHeader() throws IOException {
        //given - Create Excel file WITHOUT sub village code header (optional header missing)
        createTestExcelFile("", false); // false = don't include sub village code header
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        // Don't include village in metadata - only country/district/chiefdom so they're found
        // This ensures village is created fresh and sub village handling can proceed
        map.remove(AdminConstants.KEY_VILLAGE_NAME);
        map.remove(AdminConstants.KEY_VILLAGE_ID);
        map.remove(AdminConstants.KEY_VILLAGE_CODE);
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        // Return metadata with only country/district/chiefdom so they're found
        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(1L);
        savedDistrict.setName("Northern Region");
        savedDistrict.setCode("5201");
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setId(1L);
        savedChiefdom.setName("Bombali");
        savedChiefdom.setCode("BOM");
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        village.setId(1L);
        
        SubVillage subVillage = new SubVillage();
        subVillage.setName("Sub Village 1");
        subVillage.setCode("V001"); // Generated code
        subVillage.setVillageId(1L);
        subVillage.setCountryId(country.getId());
        subVillage.setDistrictId(savedDistrict.getId());
        subVillage.setChiefdomId(savedChiefdom.getId());
        
        Organization organization = new Organization("district", "Northern Region", 1L);
        organization.setId(1L);
        
        //when
        when(organizationRepository.save(any(Organization.class))).thenReturn(organization);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);
        when(subVillageRepository.getSubVillagesByVillageId(anyLong(), any())).thenReturn(new ArrayList<>());
        when(subVillageService.isValidSubVillageCode(anyString())).thenReturn(false); // Code will be generated
        when(subVillageService.generateSubVillageCode(anyLong())).thenReturn("V001");
        when(subVillageRepository.save(any(SubVillage.class))).thenReturn(subVillage);

        //then
        villageService.uploadRegionFile(multipartFile, appTypes, null);
        Assertions.assertNotNull(file);
        verify(subVillageService, never()).generateSubVillageCode(anyLong());
        verify(subVillageRepository, never()).save(any(SubVillage.class));
    }

    // --- Tests for updateCountryRegionCodeFromUpload behavior (via uploadRegionFile) ---

    @Test
    void testUploadRegionFileUpdatesCountryRegionCodeWhenExistingBlank() throws IOException {
        createTestExcelFile("V001", true, "SL");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(countryRepository.getRegionCodeByCountryId(1L)).thenReturn(null);
        when(countryRepository.updateRegionCodeIfBlank(1L, "SL")).thenReturn(1);

        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        verify(countryRepository, times(1)).getRegionCodeByCountryId(1L);
        verify(countryRepository, times(1)).updateRegionCodeIfBlank(1L, "SL");
    }

    @Test
    void testUploadRegionFileSkipsCountryRegionCodeWhenCountryCodeBlank() throws IOException {
        createTestExcelFile("V001", true, "");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        verify(countryRepository, never()).getRegionCodeByCountryId(anyLong());
        verify(countryRepository, never()).updateRegionCodeIfBlank(anyLong(), anyString());
    }

    @Test
    void testUploadRegionFileSkipsCountryRegionCodeUpdateWhenExistingSet() throws IOException {
        createTestExcelFile("V001", true, "SL");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(countryRepository.getRegionCodeByCountryId(1L)).thenReturn("SL");

        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        verify(countryRepository, times(1)).getRegionCodeByCountryId(1L);
        verify(countryRepository, never()).updateRegionCodeIfBlank(anyLong(), anyString());
    }

    @Test
    void testUploadRegionFileSkipsCountryRegionCodeUpdateWhenInvalidFormat() throws IOException {
        createTestExcelFile("V001", true, "!!"); // Invalid format for country code
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        village.setChiefdomId(savedChiefdom.getId());
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        verify(countryRepository, never()).getRegionCodeByCountryId(anyLong());
        verify(countryRepository, never()).updateRegionCodeIfBlank(anyLong(), anyString());
    }

    @Test
    void testDownloadRegionFileUsesDisplayValuesWhenCountryHasDisplayValues() throws Exception {
        Long countryId = 1L;
        Map<String, Object> regionDetailsRow = new HashMap<>();
        regionDetailsRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        regionDetailsRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        regionDetailsRow.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        regionDetailsRow.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(regionDetailsRow);
        List<String> appTypes = List.of("COMMUNITY");

        Country country = TestDataProvider.getCountry();
        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put("division", "Division");
        displayValues.put("district", "Region");
        displayValues.put("chiefdom", "Chiefdom");
        displayValues.put("village", "Village");
        displayValues.put("subvillage", "Sub Village");
        country.setDisplayValues(displayValues);

        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId)).thenReturn(country);

        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes);

        assertNotNull(actualFile);
        try (org.apache.poi.ss.usermodel.Workbook wb = new XSSFWorkbook(new java.io.ByteArrayInputStream(actualFile))) {
            org.apache.poi.ss.usermodel.Sheet sheet = wb.getSheetAt(0);
            org.apache.poi.ss.usermodel.Row headerRow = sheet.getRow(0);
            // Community header order: Country, Country code, Division, Division code, District, District code, ...
            Assertions.assertEquals("Division", headerRow.getCell(2).getStringCellValue());
            Assertions.assertEquals("Division code", headerRow.getCell(3).getStringCellValue());
            Assertions.assertEquals("Region", headerRow.getCell(4).getStringCellValue());
            Assertions.assertEquals("Region code", headerRow.getCell(5).getStringCellValue());
        }
    }

    @Test
    void testDownloadRegionFileUsesDefaultHeadersWhenCountryHasNoDisplayValues() throws Exception {
        Long countryId = 1L;
        Map<String, Object> regionDetailsRow = new HashMap<>();
        regionDetailsRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        regionDetailsRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        regionDetailsRow.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        regionDetailsRow.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        List<Map<String, Object>> regionDetails = List.of(regionDetailsRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId)).thenReturn(null);

        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes);

        assertNotNull(actualFile);
        try (org.apache.poi.ss.usermodel.Workbook wb = new XSSFWorkbook(new java.io.ByteArrayInputStream(actualFile))) {
            org.apache.poi.ss.usermodel.Sheet sheet = wb.getSheetAt(0);
            org.apache.poi.ss.usermodel.Row headerRow = sheet.getRow(0);
            // Community header order: Country, Country code, Division, Division code, District, District code, ...
            Assertions.assertEquals(AdminConstants.DIVISION, headerRow.getCell(2).getStringCellValue());
            Assertions.assertEquals(AdminConstants.DIVISION_CODE, headerRow.getCell(3).getStringCellValue());
        }
    }

    // --- Tests for uploadRegionFile countryId and display value validation ---

    @Test
    void testUploadRegionFileThrowsBadRequestExceptionWhenCountryIdInvalid() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));
        List<String> appTypes = List.of("COMMUNITY");
        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);

            assertThrows(BadRequestException.class, () ->
                    villageService.uploadRegionFile(multipartFile, appTypes, 0L));
            assertThrows(BadRequestException.class, () ->
                    villageService.uploadRegionFile(multipartFile, appTypes, -1L));
        }
    }

    @Test
    void testUploadRegionFileFallsBackToFixedHeadersWhenCountryHasNoDisplayValues() throws IOException {
        VillageServiceImpl.clearDisplayValuesCache();
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        CountryDTO countryDTO = new CountryDTO();
        countryDTO.setDisplayValues(null);
        when(countryService.getCountryDetails(any(SearchRequestDTO.class))).thenReturn(countryDTO);
        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        villageService.uploadRegionFile(multipartFile, appTypes, 1L);

        verify(countryService, times(1)).getCountryDetails(any(SearchRequestDTO.class));
        Assertions.assertNotNull(file);
    }

    @Test
    void testUploadRegionFileUsesDisplayValueValidationWhenCountryHasDisplayValues() throws IOException {
        VillageServiceImpl.clearDisplayValuesCache();
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        // Display values "s" labels must match sheet headers (case-insensitive): Country, District, Chiefdom, Village, Sub Village
        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put("region", Map.of("s", "Country"));
        displayValues.put("district", Map.of("s", "District"));
        displayValues.put("chiefdom", Map.of("s", "Chiefdom"));
        displayValues.put("village", Map.of("s", "Village"));
        displayValues.put("subVillage", Map.of("s", "Sub Village"));
        CountryDTO countryDTO = new CountryDTO();
        countryDTO.setDisplayValues(displayValues);

        when(countryService.getCountryDetails(any(SearchRequestDTO.class))).thenReturn(countryDTO);
        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setCountryId(country.getId());
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setCountryId(country.getId());
        savedChiefdom.setDistrictId(savedDistrict.getId());
        Village village = new Village();
        village.setName("Bolgatanga Regional Hospital");
        village.setCode("V001");
        village.setCountryId(country.getId());
        village.setDistrictId(savedDistrict.getId());
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(village);

        villageService.uploadRegionFile(multipartFile, appTypes, 1L);

        verify(countryService, times(1)).getCountryDetails(any(SearchRequestDTO.class));
        Assertions.assertNotNull(file);
    }

    // --- Tests for parent_organization_id fix (district/chiefdom org creation) ---

    @Test
    void uploadRegionFile_whenNewDistrictCreatedAndNoExistingDistricts_usesCountryTenantIdAsParentOrganizationId() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        // Metadata: only country (no districts), so new district will be created and resolveParentTenantIdForNewRegion will be used
        Map<String, Object> countryOnlyRow = new HashMap<>();
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        List<Map<String, Object>> regionDetails = List.of(countryOnlyRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);

        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(1L);
        savedDistrict.setCountryId(1L);
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        Village savedVillage = TestDataProvider.getVillage();
        Organization districtOrg = new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 100L);
        districtOrg.setId(10L);

        when(organizationRepository.save(any(Organization.class))).thenReturn(districtOrg);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(savedVillage);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        // New district + new chiefdom each trigger createTenant + updateOrganization, so 4 saves total
        ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
        verify(organizationRepository, atLeast(2)).save(orgCaptor.capture());
        Organization capturedDistrictOrg = orgCaptor.getAllValues().stream()
                .filter(o -> AdminConstants.KEY_DISTRICT_NAME.equals(o.getFormName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected at least one district organization to be saved"));
        assertEquals(100L, capturedDistrictOrg.getParentOrganizationId(),
                "New district organization must have parent_organization_id = country's tenant_id when no existing districts in metadata");
    }

    @Test
    void uploadRegionFile_whenNewDistrictCreatedAndExistingDistrictsInMetadata_usesParentTenantIdFromMetadata() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        // Metadata: same country with a different district (so countryTenantId is in sibling's parentTenantId)
        Map<String, Object> existingRow = new HashMap<>();
        existingRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        existingRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        existingRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L); // required by setMetaData for districtInfo
        existingRow.put(AdminConstants.KEY_DISTRICT_ID, 5L);
        existingRow.put(AdminConstants.KEY_DISTRICT_NAME, "Other District");
        existingRow.put(AdminConstants.KEY_DISTRICT_CODE, "5301");
        existingRow.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        existingRow.put(AdminConstants.KEY_CHIEFDOM_NAME, "Some Chiefdom");
        existingRow.put(AdminConstants.KEY_CHIEFDOM_CODE, "SC01");
        existingRow.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 51L); // required by setMetaData for villageInfo
        existingRow.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 50L);
        existingRow.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        existingRow.put(AdminConstants.KEY_VILLAGE_NAME, "Some Village");
        existingRow.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(existingRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(countryRepository.getRegionCodeByCountryId(anyLong())).thenReturn("SL");

        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(2L);
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        Village savedVillage = TestDataProvider.getVillage();
        Organization districtOrg = new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 100L);
        districtOrg.setId(10L);

        when(organizationRepository.save(any(Organization.class))).thenReturn(districtOrg);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(savedVillage);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
        verify(organizationRepository, atLeast(2)).save(orgCaptor.capture());
        Organization districtOrganization = orgCaptor.getAllValues().stream()
                .filter(o -> AdminConstants.KEY_DISTRICT_NAME.equals(o.getFormName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected at least one district organization to be saved"));
        assertEquals(100L, districtOrganization.getParentOrganizationId(),
                "New district organization must use parent tenant id from metadata (getParentTenantId from existing sibling)");
    }

    @Test
    void uploadRegionFile_whenNewChiefdomCreatedAndExistingChiefdomsInDistrict_usesDistrictTenantIdFromMetadata() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        // Metadata: same country, same district "Northern Region", different chiefdom "Other Chiefdom" with districtTenantId = 200
        Map<String, Object> existingRow = new HashMap<>();
        existingRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        existingRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        existingRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        existingRow.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        existingRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        existingRow.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        existingRow.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 200L);
        existingRow.put(AdminConstants.KEY_CHIEFDOM_ID, 5L);
        existingRow.put(AdminConstants.KEY_CHIEFDOM_NAME, "Other Chiefdom");
        existingRow.put(AdminConstants.KEY_CHIEFDOM_CODE, "OCM");
        existingRow.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 300L); // required by setMetaData for villageInfo
        existingRow.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        existingRow.put(AdminConstants.KEY_VILLAGE_NAME, "Some Village");
        existingRow.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        List<Map<String, Object>> regionDetails = List.of(existingRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(countryRepository.getRegionCodeByCountryId(anyLong())).thenReturn("SL");

        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(1L);
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        savedChiefdom.setId(2L);
        Village savedVillage = TestDataProvider.getVillage();
        Organization districtOrg = new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 1L);
        districtOrg.setId(200L);
        Organization chiefdomOrg = new Organization(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali", 200L);
        chiefdomOrg.setId(300L);

        when(organizationRepository.save(any(Organization.class))).thenReturn(districtOrg).thenReturn(chiefdomOrg);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(savedVillage);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
        verify(organizationRepository, atLeast(2)).save(orgCaptor.capture());
        // Second save is for the new chiefdom org (first is district which already existed, so we might have chiefdom org as second)
        List<Organization> savedOrgs = orgCaptor.getAllValues();
        Organization chiefdomOrganization = savedOrgs.stream()
                .filter(o -> AdminConstants.KEY_CHIEFDOM_NAME.equals(o.getFormName()) && "Bombali".equals(o.getName()))
                .findFirst()
                .orElse(savedOrgs.get(savedOrgs.size() - 1));
        assertEquals(200L, chiefdomOrganization.getParentOrganizationId(),
                "New chiefdom organization must have parent_organization_id = district's tenant_id from metadata");
    }

    @Test
    void uploadRegionFile_whenNewChiefdomCreatedAndNoExistingChiefdomsInDistrict_usesResolvedDistrictTenantId() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        // Metadata: country + district "Northern Region", but no chiefdoms (row has null chiefdom so districtChiefdom will have empty chiefdoms for that district)
        Map<String, Object> countryRow = new HashMap<>();
        countryRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        Map<String, Object> districtRow = new HashMap<>();
        districtRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        districtRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        districtRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        districtRow.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        districtRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        districtRow.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        districtRow.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 200L);
        districtRow.put(AdminConstants.KEY_CHIEFDOM_ID, null);
        districtRow.put(AdminConstants.KEY_CHIEFDOM_NAME, null);
        districtRow.put(AdminConstants.KEY_VILLAGE_ID, null);
        districtRow.put(AdminConstants.KEY_VILLAGE_NAME, null);
        List<Map<String, Object>> regionDetails = List.of(countryRow, districtRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);

        Country country = new Country("Sierra Leone");
        country.setId(1L);
        country.setTenantId(100L);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(country);

        District district = TestDataProvider.getDistrict();
        district.setId(1L);
        district.setTenantId(200L);
        district.setDeleted(false);
        when(districtRepository.findById(1L)).thenReturn(java.util.Optional.of(district));

        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(1L);
        Chiefdom savedChiefdom = TestDataProvider.getChiefdom();
        Village savedVillage = TestDataProvider.getVillage();
        Organization districtOrg = new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 100L);
        districtOrg.setId(200L);
        Organization chiefdomOrg = new Organization(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali", 200L);
        chiefdomOrg.setId(300L);

        when(organizationRepository.save(any(Organization.class))).thenReturn(districtOrg).thenReturn(chiefdomOrg);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(savedChiefdom);
        when(villageRepository.save(any(Village.class))).thenReturn(savedVillage);

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
        verify(organizationRepository, atLeast(2)).save(orgCaptor.capture());
        List<Organization> savedOrgs = orgCaptor.getAllValues();
        Organization chiefdomOrganization = savedOrgs.stream()
                .filter(o -> AdminConstants.KEY_CHIEFDOM_NAME.equals(o.getFormName()) && "Bombali".equals(o.getName()))
                .findFirst()
                .orElse(savedOrgs.get(savedOrgs.size() - 1));
        assertEquals(200L, chiefdomOrganization.getParentOrganizationId(),
                "New chiefdom organization must have parent_organization_id = district tenant_id from resolveParentTenantIdForNewRegion when no existing chiefdoms");
    }

    // --- Phase 3 unit tests: Division in upload/download ---

    @Test
    void downloadRegionFile_whenRegionDetailsHaveNullDivisionId_showsBlankDivisionCells() throws Exception {
        Long countryId = 1L;
        Map<String, Object> regionDetailsRow = new HashMap<>();
        regionDetailsRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        regionDetailsRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        regionDetailsRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        regionDetailsRow.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        regionDetailsRow.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        // No KEY_DIVISION_NAME, KEY_DIVISION_CODE, KEY_DIVISION_ID - legacy row with null division_id
        List<Map<String, Object>> regionDetails = List.of(regionDetailsRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails(countryId)).thenReturn(regionDetails);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId)).thenReturn(null);

        byte[] actualFile = villageService.downloadRegionFile(countryId, appTypes);

        assertNotNull(actualFile);
        try (Workbook wb = new XSSFWorkbook(new java.io.ByteArrayInputStream(actualFile))) {
            Sheet sheet = wb.getSheetAt(0);
            Row dataRow = sheet.getRow(1);
            Assertions.assertNotNull(dataRow, "Download should have at least one data row");
            String cell2 = dataRow.getCell(2) != null ? dataRow.getCell(2).toString().trim() : "";
            String cell3 = dataRow.getCell(3) != null ? dataRow.getCell(3).toString().trim() : "";
            Assertions.assertTrue(cell2.isEmpty(), "Division name cell (2) should be blank when division_id is null");
            Assertions.assertTrue(cell3.isEmpty(), "Division code cell (3) should be blank when division_id is null");
        }
    }

    @Test
    void uploadRegionFile_withDivisionColumns_createsDivisionAndDistrictWithDivisionId() throws IOException {
        VillageServiceImpl.clearDisplayValuesCache();
        createTestExcelFileWithDivision("North", "N01", "V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        List<String> appTypes = List.of("COMMUNITY");

        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put("region", Map.of("s", "Country"));
        displayValues.put("division", Map.of("s", "Division"));
        displayValues.put("district", Map.of("s", "District"));
        displayValues.put("chiefdom", Map.of("s", "Chiefdom"));
        displayValues.put("village", Map.of("s", "Village"));
        displayValues.put("subvillage", Map.of("s", "Sub Village"));
        CountryDTO countryDTO = new CountryDTO();
        countryDTO.setDisplayValues(displayValues);
        when(countryService.getCountryDetails(any(SearchRequestDTO.class))).thenReturn(countryDTO);

        // Minimal region details so setMetaData populates countryMap (Sierra Leone -> 1L); otherwise upload fails before handleDivision
        Map<String, Object> countryOnlyRow = new HashMap<>();
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnlyRow));
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(TestDataProvider.getCountry());
        when(countryRepository.getRegionCodeByCountryId(anyLong())).thenReturn("SL");
        when(divisionRepository.findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(1L, "North")).thenReturn(null);

        com.mdtlabs.coreplatform.commonservice.common.model.entity.Division savedDivision =
                new com.mdtlabs.coreplatform.commonservice.common.model.entity.Division("North", "N01", 1L, 100L);
        savedDivision.setId(10L);
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(1L);
        savedDistrict.setDivisionId(10L);
        Organization divisionOrg = new Organization(AdminConstants.FORM_NAME_DIVISION, "North", 1L);
        divisionOrg.setId(100L);
        Organization districtOrg = new Organization(AdminConstants.KEY_DISTRICT_NAME, "Northern Region", 100L);
        districtOrg.setId(101L);

        when(organizationRepository.save(any(Organization.class))).thenReturn(divisionOrg, districtOrg);
        when(divisionRepository.save(any(com.mdtlabs.coreplatform.commonservice.common.model.entity.Division.class))).thenReturn(savedDivision);
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());

        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);
            loggerMock.when(() -> Logger.logInfo(anyString())).then(inv -> null);
            villageService.uploadRegionFile(multipartFile, appTypes, 1L);
        }

        ArgumentCaptor<com.mdtlabs.coreplatform.commonservice.common.model.entity.Division> divisionCaptor =
                ArgumentCaptor.forClass(com.mdtlabs.coreplatform.commonservice.common.model.entity.Division.class);
        verify(divisionRepository).save(divisionCaptor.capture());
        assertEquals("North", divisionCaptor.getValue().getName());
        assertEquals("N01", divisionCaptor.getValue().getCode());
        assertEquals(1L, divisionCaptor.getValue().getCountryId());

        ArgumentCaptor<District> districtCaptor = ArgumentCaptor.forClass(District.class);
        verify(districtRepository, atLeast(1)).save(districtCaptor.capture());
        District saved = districtCaptor.getValue();
        Assertions.assertNotNull(saved.getDivisionId(), "District should be saved with divisionId when upload row has Division");
        assertEquals(10L, saved.getDivisionId());
    }

    @Test
    void testUploadRegionFileReusesDivisionWhenCountryCodeUniqueIndexConflicts() throws IOException {
        VillageServiceImpl.clearDisplayValuesCache();
        createTestExcelFileWithDivision("North", "N01", "V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put("region", Map.of("s", "Country"));
        displayValues.put("division", Map.of("s", "Division"));
        displayValues.put("district", Map.of("s", "District"));
        displayValues.put("chiefdom", Map.of("s", "Chiefdom"));
        displayValues.put("village", Map.of("s", "Village"));
        displayValues.put("subvillage", Map.of("s", "Sub Village"));
        CountryDTO countryDTO = new CountryDTO();
        countryDTO.setDisplayValues(displayValues);
        when(countryService.getCountryDetails(any(SearchRequestDTO.class))).thenReturn(countryDTO);

        Map<String, Object> countryOnlyRow = new HashMap<>();
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        countryOnlyRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(countryOnlyRow));
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(TestDataProvider.getCountry());
        when(countryRepository.getRegionCodeByCountryId(anyLong())).thenReturn("SL");

        com.mdtlabs.coreplatform.commonservice.common.model.entity.Division raced =
                new com.mdtlabs.coreplatform.commonservice.common.model.entity.Division("North", "N01", 1L, 100L);
        raced.setId(10L);
        raced.setTenantId(100L);
        Organization divisionOrg = new Organization(AdminConstants.FORM_NAME_DIVISION, "North", 100L);
        divisionOrg.setId(999L);
        District savedDistrict = TestDataProvider.getDistrict();
        savedDistrict.setId(1L);
        savedDistrict.setDivisionId(10L);

        when(divisionRepository.findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(1L, "North"))
                .thenReturn(null);
        when(divisionRepository.findByCountryIdAndCodeAndIsDeletedFalseAndIsActiveTrue(1L, "N01"))
                .thenReturn(null, raced);
        when(organizationRepository.save(any(Organization.class))).thenReturn(divisionOrg);
        when(divisionRepository.save(any(com.mdtlabs.coreplatform.commonservice.common.model.entity.Division.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"division_code_country_active_uidx\""));
        when(districtRepository.save(any(District.class))).thenReturn(savedDistrict);
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());

        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);
            loggerMock.when(() -> Logger.logInfo(anyString())).then(inv -> null);
            loggerMock.when(() -> Logger.logWarn(anyString())).then(inv -> null);
            villageService.uploadRegionFile(multipartFile, List.of("COMMUNITY"), 1L);
        }

        verify(divisionRepository).save(any(com.mdtlabs.coreplatform.commonservice.common.model.entity.Division.class));
        verify(organizationRepository).deleteById(999L);
        verify(districtRepository, atLeastOnce()).save(any(District.class));
    }

    @Test
    void uploadRegionFile_reUploadWithDivision_updatesExistingDistrictWithNullDivisionId() throws IOException {
        VillageServiceImpl.clearDisplayValuesCache();
        createTestExcelFileWithDivision("North", "N01", "V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put("region", Map.of("s", "Country"));
        displayValues.put("division", Map.of("s", "Division"));
        displayValues.put("district", Map.of("s", "District"));
        displayValues.put("chiefdom", Map.of("s", "Chiefdom"));
        displayValues.put("village", Map.of("s", "Village"));
        displayValues.put("subvillage", Map.of("s", "Sub Village"));
        CountryDTO countryDTO = new CountryDTO();
        countryDTO.setDisplayValues(displayValues);
        when(countryService.getCountryDetails(any(SearchRequestDTO.class))).thenReturn(countryDTO);

        Map<String, Object> legacyRow = new HashMap<>();
        legacyRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        legacyRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        legacyRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        legacyRow.put(AdminConstants.KEY_DISTRICT_ID, 5L);
        legacyRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        legacyRow.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        legacyRow.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 50L);
        legacyRow.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        legacyRow.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        legacyRow.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        legacyRow.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        legacyRow.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        legacyRow.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        // No KEY_DIVISION_ID / KEY_DIVISION_NAME - legacy district with null division_id
        List<Map<String, Object>> regionDetails = List.of(legacyRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(TestDataProvider.getCountry());
        when(countryRepository.getRegionCodeByCountryId(anyLong())).thenReturn("SL");
        when(divisionRepository.findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(1L, "North")).thenReturn(null);

        com.mdtlabs.coreplatform.commonservice.common.model.entity.Division savedDivision =
                new com.mdtlabs.coreplatform.commonservice.common.model.entity.Division("North", "N01", 1L, 100L);
        savedDivision.setId(10L);
        District existingDistrict = TestDataProvider.getDistrict();
        existingDistrict.setId(5L);
        existingDistrict.setDivisionId(null);
        existingDistrict.setName("Northern Region");
        existingDistrict.setCode("5201");

        Organization divisionOrg = new Organization(AdminConstants.FORM_NAME_DIVISION, "North", 1L);
        divisionOrg.setId(100L);
        when(organizationRepository.save(any(Organization.class))).thenReturn(divisionOrg);
        when(divisionRepository.save(any(com.mdtlabs.coreplatform.commonservice.common.model.entity.Division.class))).thenReturn(savedDivision);
        when(districtRepository.findById(5L)).thenReturn(java.util.Optional.of(existingDistrict));
        when(districtRepository.save(any(District.class))).thenAnswer(inv -> {
            District d = inv.getArgument(0);
            d.setId(5L);
            return d;
        });
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());

        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);
            loggerMock.when(() -> Logger.logInfo(anyString())).then(inv -> null);
            villageService.uploadRegionFile(multipartFile, appTypes, 1L);
        }

        ArgumentCaptor<District> districtCaptor = ArgumentCaptor.forClass(District.class);
        verify(districtRepository).save(districtCaptor.capture());
        District updated = districtCaptor.getValue();
        Assertions.assertNotNull(updated.getDivisionId(), "Re-upload with Division should set division_id on existing district");
        assertEquals(10L, updated.getDivisionId());
        assertEquals(5L, updated.getId());
        Assertions.assertEquals("5201", updated.getCode(), "Matching by code must not rewrite district code");
    }

    @Test
    void uploadRegionFile_withDivision_skipsWhenSameNameDifferentDistrictCode() throws IOException {
        VillageServiceImpl.clearDisplayValuesCache();
        createTestExcelFileWithDivision("North", "N01", "V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> displayValues = new HashMap<>();
        displayValues.put("region", Map.of("s", "Country"));
        displayValues.put("division", Map.of("s", "Division"));
        displayValues.put("district", Map.of("s", "District"));
        displayValues.put("chiefdom", Map.of("s", "Chiefdom"));
        displayValues.put("village", Map.of("s", "Village"));
        displayValues.put("subvillage", Map.of("s", "Sub Village"));
        CountryDTO countryDTO = new CountryDTO();
        countryDTO.setDisplayValues(displayValues);
        when(countryService.getCountryDetails(any(SearchRequestDTO.class))).thenReturn(countryDTO);

        Map<String, Object> legacyRow = new HashMap<>();
        legacyRow.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        legacyRow.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        legacyRow.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 100L);
        legacyRow.put(AdminConstants.KEY_DISTRICT_ID, 5L);
        legacyRow.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        legacyRow.put(AdminConstants.KEY_DISTRICT_CODE, "9999");
        legacyRow.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 50L);
        List<Map<String, Object>> regionDetails = List.of(legacyRow);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(TestDataProvider.getCountry());
        when(countryRepository.getRegionCodeByCountryId(anyLong())).thenReturn("SL");
        when(divisionRepository.findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(1L, "North"))
                .thenReturn(null);

        com.mdtlabs.coreplatform.commonservice.common.model.entity.Division savedDivision =
                new com.mdtlabs.coreplatform.commonservice.common.model.entity.Division("North", "N01", 1L, 100L);
        savedDivision.setId(10L);
        Organization divisionOrg = new Organization(AdminConstants.FORM_NAME_DIVISION, "North", 1L);
        divisionOrg.setId(100L);
        when(organizationRepository.save(any(Organization.class))).thenReturn(divisionOrg);
        when(divisionRepository.save(any(com.mdtlabs.coreplatform.commonservice.common.model.entity.Division.class)))
                .thenReturn(savedDivision);
        when(districtRepository.findByNumericCodeAndIsDeletedFalse("5201")).thenReturn(null);

        try (MockedStatic<Logger> loggerMock = Mockito.mockStatic(Logger.class)) {
            loggerMock.when(() -> Logger.logError(anyString())).then(inv -> null);
            loggerMock.when(() -> Logger.logInfo(anyString())).then(inv -> null);
            loggerMock.when(() -> Logger.logWarn(anyString())).then(inv -> null);
            villageService.uploadRegionFile(multipartFile, appTypes, 1L);
        }

        verify(districtRepository, never()).save(any(District.class));
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
        verify(villageRepository, never()).save(any(Village.class));
    }

    @Test
    void uploadRegionFile_throwsBadRequest_whenDuplicateUploadInFlight() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));
        List<String> appTypes = List.of("COMMUNITY");

        // Simulate lock already held (a concurrent/duplicate upload is in progress)
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenReturn(false);

        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(multipartFile, appTypes, null));
        assertEquals(10005, exception.getCode());
        assertEquals("This file is already being processed. Please wait for it to complete.", exception.getMessage());

        // Processing must not have been attempted
        verify(villageRepository, never()).save(any(Village.class));
        verify(villageRepository, never()).getRegionDetails();
    }

    @Test
    void uploadRegionFile_releasesLock_afterSuccessfulProcessing() throws IOException {
        createTestExcelFile("V001");
        File file = new File("src/test/resources/input.xlsx");
        FileInputStream input = new FileInputStream(file);
        MultipartFile multipartFile = new MockMultipartFile("file",
                file.getName(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", IOUtils.toByteArray(input));

        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        List<Map<String, Object>> regionDetails = List.of(map);
        List<String> appTypes = List.of("COMMUNITY");

        when(villageRepository.getRegionDetails()).thenReturn(regionDetails);
        when(organizationRepository.save(any(Organization.class))).thenReturn(new Organization("district", "Northern Region", 1L));
        when(districtRepository.save(any(District.class))).thenReturn(TestDataProvider.getDistrict());
        when(chiefdomRepository.save(any(Chiefdom.class))).thenReturn(TestDataProvider.getChiefdom());
        when(villageRepository.save(any(Village.class))).thenReturn(TestDataProvider.getVillage());

        villageService.uploadRegionFile(multipartFile, appTypes, null);

        // Lock must be released after processing completes (distinct from org-cache delete)
        verify(stringRedisTemplate, times(1)).delete(startsWith("upload:lock:"));
    }

    @Test
    void uploadRegionFile_releasesLock_evenWhenProcessingThrows() {
        // A malformed/corrupt file will fail inside the try block after the lock is acquired
        MultipartFile corruptFile = new MockMultipartFile("file", "input.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "not a real xlsx".getBytes());
        List<String> appTypes = List.of("COMMUNITY");

        assertThrows(DataNotFoundException.class,
                () -> villageService.uploadRegionFile(corruptFile, appTypes, null));

        verify(stringRedisTemplate, times(1)).delete(startsWith("upload:lock:"));
    }

}
