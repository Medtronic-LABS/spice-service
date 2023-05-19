package com.mdtlabs.coreplatform.spiceservice.inventory.service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.spice.InventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationInventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.spice.Brand;
import com.mdtlabs.coreplatform.common.model.entity.spice.Classification;
import com.mdtlabs.coreplatform.common.model.entity.spice.ClassificationBrand;
import com.mdtlabs.coreplatform.common.model.entity.spice.CountryClassification;
import com.mdtlabs.coreplatform.common.model.entity.spice.DosageForm;
import com.mdtlabs.coreplatform.common.model.entity.spice.Inventory;
import com.mdtlabs.coreplatform.common.model.entity.spice.Medication;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.inventory.repository.InventoryRepositary;
import com.mdtlabs.coreplatform.spiceservice.util.TestConstants;
import org.modelmapper.ModelMapper;
import com.mdtlabs.coreplatform.spiceservice.inventory.service.impl.InventoryServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.brand.repository.BrandRepository;
import com.mdtlabs.coreplatform.spiceservice.classification.repository.ClassificationRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.ClassificationBrandRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.CountryClassificationRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.DosageFormRepository;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.internal.InheritingConfiguration;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryServiceImplTest {
    @InjectMocks
    private InventoryServiceImpl inventoryService;
    @Mock
    private InventoryRepositary inventoryRepositary;
    @Mock
    private AdminApiInterface adminApiInterface;
    @Mock
    private ClassificationRepository classificationRepository;
    @Mock
    private DosageFormRepository dosageFormRepository;
    @Mock
    private BrandRepository brandRepository;
    @Mock
    private CountryClassificationRepository countryClassificationRepository;
    @Mock
    private ClassificationBrandRepository classificationBrandRepository;
    @Mock
    private RestTemplate restTemplate;
    @Mock
    private DiscoveryClient discoveryClient;
    private Map<String, String> inventoryResponse;
    @Mock
    private ModelMapper mapper;
    private Map<String, Boolean> inventoryStatusResponse;
    private ResponseEntity<Boolean> validationReponseEntity;
    private ResponseEntity<List<Medication>> medicationReponseEntity;
    private static MockedStatic<CommonUtil> commonUtil;
    private static MockedStatic<UserSelectedTenantContextHolder> userSelectedTenantContextHolder;

    @Test
    @DisplayName("Add new Inventory")
    void addNewInventory() throws ParseException {
        //given
        InventoryDTO inventoryDTO = TestDataProvider.getInventoryDTO();
        List<Inventory> inventoryList = new ArrayList<Inventory>();
        Inventory inventoryObj = new Inventory();
        inventoryObj.setDispensedDate(inventoryDTO.getDispensedDate());
        inventoryObj.setDispensedQuantity(inventoryDTO.getDispensedQuantity());
        inventoryObj.setMedicationName(inventoryDTO.getMedicationName());
        inventoryObj.setInventoryId(inventoryDTO.getInventoryId());
        inventoryObj.setFillPrescription(inventoryDTO.getFillPrescription());
        inventoryObj.setProductNumber(inventoryDTO.getProductNumber());
        inventoryObj.setNotes(inventoryDTO.getNotes());
        inventoryList.add(inventoryObj);
        List<InventoryDTO> inventoryDTOs = Arrays.asList(inventoryDTO);
        //when
        when(inventoryRepositary.saveAll(inventoryList)).thenReturn(inventoryList);
        //then
        inventoryResponse = inventoryService.addNewInventory(inventoryDTOs);
        Assertions.assertEquals(Constants.QUALIPHARM_INVENTORY_MSG, inventoryResponse.get(Constants.MESSAGE));
    }

    @Test
    @DisplayName("Add new Medication")
    void addNewMedication() {
        //given
        MedicationInventoryDTO medicationInventoryDTO = TestDataProvider.getMedicationInventoryDTO();
        String token = TestConstants.TOKEN;
        commonUtil = mockStatic(CommonUtil.class);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn(token);
        Country country = TestDataProvider.getCountry();
        country.setTenantId(TestConstants.ONE);
        //when
        when(adminApiInterface.getCountryByName(token, null, medicationInventoryDTO.getCountry())).thenReturn(country);
        Classification classification = TestDataProvider.getClassification();
        when(classificationRepository.findByNameAndIsDeletedFalse(medicationInventoryDTO.getClassificationName())).thenReturn(null);
        when(classificationRepository.save(new Classification(medicationInventoryDTO.getClassificationName()))).thenReturn(classification);
        Brand brand = TestDataProvider.getBrand();
        when(brandRepository.findByNameAndIsDeletedFalse(medicationInventoryDTO.getBrand())).thenReturn(null);
        when(brandRepository.save(new Brand(medicationInventoryDTO.getBrand()))).thenReturn(brand);
        DosageForm dosageForm = TestDataProvider.getDosageForm();
        when(dosageFormRepository.findByNameAndIsDeletedFalse(medicationInventoryDTO.getDosageForm())).thenReturn(null);
        when(dosageFormRepository.save(new DosageForm(medicationInventoryDTO.getDosageForm()))).thenReturn(dosageForm);
        CountryClassification countryClassification = TestDataProvider.getCountryClassification();
        when(countryClassificationRepository.findByCountryIdAndClassificationIdAndIsDeletedFalse(country.getId(), classification.getId())).thenReturn(null);
        when(countryClassificationRepository.save(new CountryClassification(country.getId(), classification))).thenReturn(countryClassification);
        ClassificationBrand classificationBrand = TestDataProvider.getClassificationBrand();
        when(classificationBrandRepository.findByCountryIdAndClassificationIdAndBrandIdAndIsDeletedFalse(country.getId(), classification.getId(), brand.getId())).thenReturn(null);
        when(classificationBrandRepository.save(new ClassificationBrand(country.getId(), classification.getId(), brand))).thenReturn(classificationBrand);
        MedicationDTO medicationDTO = new MedicationDTO();
        medicationDTO.setCountryId(country.getId());
        medicationDTO.setTenantId(country.getTenantId());
        medicationDTO.setClassificationId(classification.getId());
        medicationDTO.setClassificationName(classification.getName());
        medicationDTO.setBrandId(brand.getId());
        medicationDTO.setBrandName(brand.getName());
        medicationDTO.setDosageFormId(dosageForm.getId());
        medicationDTO.setDosageFormName(dosageForm.getName());
        medicationDTO.setMedicationName(medicationInventoryDTO.getName());
        when(adminApiInterface.validateMedication(token, null, medicationDTO)).thenReturn(validationReponseEntity);
        Medication medication = new Medication();
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(mapper.map(medicationDTO, Medication.class)).thenReturn(medication);
        medication.setIsQualipharmEnabled(true);
        medication.setProductNumber(medicationInventoryDTO.getProductNumber());
        when(adminApiInterface.addMedication(token, null, List.of(medication))).thenReturn(medicationReponseEntity);
        //then
        inventoryResponse = inventoryService.addNewMedication(medicationInventoryDTO);
        Assertions.assertEquals(Constants.QUALIPHARM_MEDICATION_MSG, inventoryResponse.get(Constants.MESSAGE));
        commonUtil.close();
    }

    @Test
    @DisplayName("Add existing Medication in service implementation")
    void addExistingMedication() {
        //given
        MedicationInventoryDTO medicationInventoryDTO = TestDataProvider.getMedicationInventoryDTO();
        String token = TestConstants.TOKEN;
        commonUtil = mockStatic(CommonUtil.class);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn(token);
        Country country = TestDataProvider.getCountry();
        country.setTenantId(TestConstants.ONE);
        //when
        when(adminApiInterface.getCountryByName(token, null, medicationInventoryDTO.getCountry())).thenReturn(country);
        Classification classification = TestDataProvider.getClassification();
        when(classificationRepository.findByNameAndIsDeletedFalse(medicationInventoryDTO.getClassificationName())).thenReturn(classification);
        Brand brand = TestDataProvider.getBrand();
        when(brandRepository.findByNameAndIsDeletedFalse(medicationInventoryDTO.getBrand())).thenReturn(brand);
        DosageForm dosageForm = TestDataProvider.getDosageForm();
        when(dosageFormRepository.findByNameAndIsDeletedFalse(medicationInventoryDTO.getDosageForm())).thenReturn(dosageForm);
        CountryClassification countryClassification = TestDataProvider.getCountryClassification();
        when(countryClassificationRepository.findByCountryIdAndClassificationIdAndIsDeletedFalse(country.getId(), classification.getId())).thenReturn(countryClassification);
        ClassificationBrand classificationBrand = TestDataProvider.getClassificationBrand();
        when(classificationBrandRepository.findByCountryIdAndClassificationIdAndBrandIdAndIsDeletedFalse(country.getId(), classification.getId(), brand.getId())).thenReturn(classificationBrand);
        MedicationDTO medicationDTO = new MedicationDTO();
        medicationDTO.setCountryId(country.getId());
        medicationDTO.setTenantId(country.getTenantId());
        medicationDTO.setClassificationId(classification.getId());
        medicationDTO.setClassificationName(classification.getName());
        medicationDTO.setBrandId(brand.getId());
        medicationDTO.setBrandName(brand.getName());
        medicationDTO.setDosageFormId(dosageForm.getId());
        medicationDTO.setDosageFormName(dosageForm.getName());
        medicationDTO.setMedicationName(medicationInventoryDTO.getName());
        when(adminApiInterface.validateMedication(token, null, medicationDTO)).thenReturn(validationReponseEntity);
        Medication medication = new Medication();
        when(mapper.getConfiguration()).thenReturn(new InheritingConfiguration());
        when(mapper.map(medicationDTO, Medication.class)).thenReturn(medication);
        medication.setIsQualipharmEnabled(true);
        medication.setProductNumber(medicationInventoryDTO.getProductNumber());
        when(adminApiInterface.addMedication(token, null, List.of(medication))).thenReturn(medicationReponseEntity);
        //then
        inventoryResponse = inventoryService.addNewMedication(medicationInventoryDTO);
        Assertions.assertEquals(Constants.QUALIPHARM_MEDICATION_MSG, inventoryResponse.get(Constants.MESSAGE));
        commonUtil.close();
    }

    @Test
    @DisplayName("Spice login without username")
    void loginSpiceWithoutUsername() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setPassword(TestConstants.PLAIN_PASSWORD);
        //then
        Assertions.assertThrows(BadCredentialsException.class,
                () -> inventoryService.loginSpice(requestDTO));
    }

    @Test
    @DisplayName("Spice login without password")
    void loginSpiceWithoutPassword() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setUsername(TestConstants.USER_NAME);
        //then
        Assertions.assertThrows(BadCredentialsException.class,
                () -> inventoryService.loginSpice(requestDTO));
    }

    @Test
    @DisplayName("Spice login in service implementation")
    void loginSpice() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setUsername(TestConstants.USER_NAME);
        requestDTO.setPassword(TestConstants.PLAIN_PASSWORD);
        ReflectionTestUtils.setField(inventoryService, TestConstants.CRYPTO_SECRET_KEY, TestConstants.SALT_KEY);
        String hashedPassword = inventoryService.getHashedPassword(TestConstants.PLAIN_PASSWORD);
        ServiceInstance serviceInstance = mock(ServiceInstance.class);
        //when
        when(serviceInstance.getUri()).thenReturn(URI.create(TestConstants.AUTH_SERVICE_URI));
        when(discoveryClient.getInstances(Constants.AUTH_SERVICE)).thenReturn(List.of(serviceInstance));
        String url = TestConstants.AUTH_SERVICE_URI + Constants.SESSION_PATH;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        LinkedMultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        map.add(Constants.USERNAME, TestConstants.USER_NAME);
        map.add(Constants.PASSWORD, hashedPassword);
        HttpEntity<LinkedMultiValueMap<String, String>> request = new HttpEntity<LinkedMultiValueMap<String, String>>(
                map, headers);
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.add(Constants.AUTHORIZATION_HEADER, TestConstants.TOKEN);
        ResponseEntity<String> responseDetails = new ResponseEntity<>(responseHeaders, HttpStatus.OK);
        when(restTemplate.exchange(url, HttpMethod.POST, request, String.class)).thenReturn(responseDetails);
        //then
        inventoryResponse = inventoryService.loginSpice(requestDTO);
        Assertions.assertEquals(TestConstants.USER_NAME, inventoryResponse.get(Constants.USERNAME));
        Assertions.assertEquals(TestConstants.TOKEN, inventoryResponse.get(Constants.TOKEN));
    }
    
    @Test
    @DisplayName("Spice login without header body")
    void loginSpiceWithoutResponseBody() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setUsername(TestConstants.USER_NAME);
        requestDTO.setPassword(TestConstants.PLAIN_PASSWORD);
        ReflectionTestUtils.setField(inventoryService, TestConstants.CRYPTO_SECRET_KEY, TestConstants.SALT_KEY);
        String hashedPassword = inventoryService.getHashedPassword(TestConstants.PLAIN_PASSWORD);
        ServiceInstance serviceInstance = mock(ServiceInstance.class);
        //when
        when(serviceInstance.getUri()).thenReturn(URI.create(TestConstants.AUTH_SERVICE_URI));
        when(discoveryClient.getInstances(Constants.AUTH_SERVICE)).thenReturn(List.of(serviceInstance));
        String url = TestConstants.AUTH_SERVICE_URI + Constants.SESSION_PATH;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        LinkedMultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        map.add(Constants.USERNAME, TestConstants.USER_NAME);
        map.add(Constants.PASSWORD, hashedPassword);
        HttpEntity<LinkedMultiValueMap<String, String>> request = new HttpEntity<LinkedMultiValueMap<String, String>>(
                map, headers);
        ResponseEntity<String> responseDetails = new ResponseEntity<>(HttpStatus.OK);
        when(restTemplate.exchange(url, HttpMethod.POST, request, String.class)).thenReturn(responseDetails);
        //then
        Assertions.assertThrows(BadRequestException.class,
                () -> inventoryService.loginSpice(requestDTO));
    }
    
    @Test
    @DisplayName("Spice login negative case in service implementation")
    void loginSpiceNegativeCase() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setUsername(TestConstants.USER_NAME);
        requestDTO.setPassword(TestConstants.PLAIN_PASSWORD);
        ReflectionTestUtils.setField(inventoryService, TestConstants.CRYPTO_SECRET_KEY, TestConstants.SALT_KEY);
        String hashedPassword = inventoryService.getHashedPassword(TestConstants.PLAIN_PASSWORD);
        ServiceInstance serviceInstance = mock(ServiceInstance.class);
        //when
        when(serviceInstance.getUri()).thenReturn(URI.create(TestConstants.AUTH_SERVICE_URI));
        when(discoveryClient.getInstances(Constants.AUTH_SERVICE)).thenReturn(List.of(serviceInstance));
        String url = TestConstants.AUTH_SERVICE_URI + Constants.SESSION_PATH;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        LinkedMultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        map.add(Constants.USERNAME, TestConstants.USER_NAME);
        map.add(Constants.PASSWORD, hashedPassword);
        HttpEntity<LinkedMultiValueMap<String, String>> request = new HttpEntity<LinkedMultiValueMap<String, String>>(
                map, headers);
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.add(Constants.AUTHORIZATION_HEADER, null);
        ResponseEntity<String> responseDetails = new ResponseEntity<>(responseHeaders, HttpStatus.OK);
        when(restTemplate.exchange(url, HttpMethod.POST, request, String.class)).thenReturn(responseDetails);
        //then
        Assertions.assertThrows(BadRequestException.class,
                () -> inventoryService.loginSpice(requestDTO));
    }

    @Test
    @DisplayName("Inventory Status without country")
    void getInventoryStatusWithoutCountry() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        //then
        Assertions.assertThrows(DataNotAcceptableException.class,
                () -> inventoryService.getInventoryStatus(requestDTO));
    }

    @Test
    @DisplayName("Inventory Status (Enabled)")
    void getInventoryStatus() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setCountryId(TestConstants.ONE);
        long tenantId = TestConstants.ONE;
        String token = TestConstants.TOKEN;
        commonUtil = mockStatic(CommonUtil.class);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn(token);
        userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);
        userSelectedTenantContextHolder.when(UserSelectedTenantContextHolder::get).thenReturn(tenantId);
        Country country = TestDataProvider.getCountry();
        country.setIsQualipharmEnabled(true);
        //when
        when(adminApiInterface.getCountryById(token, tenantId, requestDTO.getCountryId())).thenReturn(country);
        //then
        inventoryStatusResponse = inventoryService.getInventoryStatus(requestDTO);
        Assertions.assertTrue(inventoryStatusResponse.get(Constants.IS_QUALIPHARM_ENABLED));
        commonUtil.close();
        userSelectedTenantContextHolder.close();
    }

    @Test
    @DisplayName("Inventory Status (Disabled)")
    void getInventoryStatusDisabled() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDto();
        requestDTO.setCountryId(TestConstants.ONE);
        long tenantId = TestConstants.ONE;
        String token = TestConstants.TOKEN;
        commonUtil = mockStatic(CommonUtil.class);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn(token);
        userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);
        userSelectedTenantContextHolder.when(UserSelectedTenantContextHolder::get).thenReturn(tenantId);
        Country country = TestDataProvider.getCountry();
        //when
        when(adminApiInterface.getCountryById(token, tenantId, requestDTO.getCountryId())).thenReturn(country);
        //then
        inventoryStatusResponse = inventoryService.getInventoryStatus(requestDTO);
        Assertions.assertFalse(inventoryStatusResponse.get(Constants.IS_QUALIPHARM_ENABLED));
        commonUtil.close();
        userSelectedTenantContextHolder.close();
    }
}
