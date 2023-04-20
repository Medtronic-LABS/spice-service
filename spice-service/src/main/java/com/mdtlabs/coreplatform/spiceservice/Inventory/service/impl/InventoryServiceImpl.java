package com.mdtlabs.coreplatform.spiceservice.Inventory.service.impl;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Formatter;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.MedicationInventoryDTO;
import com.mdtlabs.coreplatform.common.model.entity.Country;
import com.mdtlabs.coreplatform.common.model.entity.spice.Brand;
import com.mdtlabs.coreplatform.common.model.entity.spice.Classification;
import com.mdtlabs.coreplatform.common.model.entity.spice.ClassificationBrand;
import com.mdtlabs.coreplatform.common.model.entity.spice.CountryClassification;
import com.mdtlabs.coreplatform.common.model.entity.spice.DosageForm;
import com.mdtlabs.coreplatform.common.model.entity.spice.Inventory;
import com.mdtlabs.coreplatform.common.model.entity.spice.Medication;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.brand.repository.BrandRepository;
import com.mdtlabs.coreplatform.spiceservice.classification.repository.ClassificationRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.ClassificationBrandRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.CountryClassificationRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.DosageFormRepository;
import org.json.JSONObject;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.data.redis.core.RedisTemplate;


import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.ErrorConstants;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.model.dto.spice.InventoryDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.QualipharmApiInterface;
import com.mdtlabs.coreplatform.spiceservice.Inventory.repository.InventoryRepositary;
import com.mdtlabs.coreplatform.spiceservice.Inventory.service.InventoryService;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import static org.hibernate.internal.util.StringHelper.isBlank;

/**
 * This class implements the Inventory interface and contains actual
 * business logic to perform operations on Inventory entity.
 */
@Service
public class InventoryServiceImpl implements InventoryService {

    private ModelMapper mapper = new ModelMapper();
    @Value("${app.cryptoSecretKey}")
    private String cryptoSecretKey;
    @Autowired
    private InventoryRepositary inventoryRepositary;

    @Autowired
    private AdminApiInterface adminApiInterface;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ClassificationRepository classificationRepository;

    @Autowired
    private DosageFormRepository dosageFormRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private CountryClassificationRepository countryClassificationRepository;

    @Autowired
    private ClassificationBrandRepository classificationBrandRepository;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private QualipharmApiInterface qualipharmApiInterface;

    @Autowired
    private DiscoveryClient discoveryClient;

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> addNewInventory(List<InventoryDTO> inventoryDTO) {
        Map<String, String> responseMap = new HashMap<String, String>();
        List<Inventory> inventoryList = new ArrayList<Inventory>();
        for (InventoryDTO inventory : inventoryDTO) {
            Inventory inventoryObj = new Inventory();
            inventoryObj.setDispensedDate(inventory.getDispensed_date());
            inventoryObj.setDispensedQuantity(inventory.getDispensed_quantity());
            inventoryObj.setMedicationName(inventory.getMedication_name());
            inventoryObj.setInventoryId(inventory.getInventory_id());
            inventoryObj.setFillPrescription(inventory.getFill_prescription());
            inventoryObj.setProductNumber(inventory.getProduct_number());
            inventoryObj.setNotes(inventory.getNotes());
            inventoryList.add(inventoryObj);
        }
        inventoryRepositary.saveAll(inventoryList);
        responseMap.put(Constants.MESSAGE, Constants.QUALIPHARM_INVENTORY_MSG);
        return responseMap;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> addNewMedication(MedicationInventoryDTO medicationInventoryDTO) {
        Map<String, String> responseMap = new HashMap<String, String>();
        String token = CommonUtil.getAuthToken();
        Country country = adminApiInterface.getCountryByName(token, null, medicationInventoryDTO.getCountry());
        Classification classification = findOrCreateClassification(medicationInventoryDTO.getClassification_name());
        Brand brand = findOrCreateBrand(medicationInventoryDTO.getBrand());
        DosageForm dosageForm = findOrCreateDosageForm(medicationInventoryDTO.getDosage_form());
        findOrCreateCountryClassification(country.getId(), classification);
        findOrCreateCountryClassificationBrand(country.getId(), classification.getId(), brand);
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
        adminApiInterface.validateMedication(token, null, medicationDTO);
        Medication medication = new Medication();
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        mapper.map(medicationDTO, medication);
        medication.setIsQualipharmEnabled(true);
        medication.setProductNumber(medicationInventoryDTO.getProduct_number());
        adminApiInterface.addMedication(token, null, List.of(medication));
        responseMap.put(Constants.MESSAGE, Constants.QUALIPHARM_MEDICATION_MSG);
        return responseMap;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> loginSpice(RequestDTO requestDTO) {
        String username = requestDTO.getUsername();
        String password = requestDTO.getPassword();
        if ((isBlank(username)) || (isBlank(password))) {
            throw new BadCredentialsException(ErrorConstants.ERROR_USERNAME_PASSWORD_BLANK);
        }
        password = getHashedPassword(password);
        String url = getAdminServiceInfo() + Constants.SESSION_PATH;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        LinkedMultiValueMap<String, String> map = new LinkedMultiValueMap<String, String>();
        Map<String, String> responseMap = new HashMap<String, String>();
        map.add(Constants.USERNAME, username);
        map.add(Constants.PASSWORD, password);
        HttpEntity<LinkedMultiValueMap<String, String>> request = new HttpEntity<LinkedMultiValueMap<String, String>>(
                map, headers);
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, request, String.class);
        try {
            if (!Objects.isNull(response.getHeaders()) && !Objects.isNull(response.getHeaders().get(Constants.AUTHORIZATION))) {
                JSONObject userDetails = new JSONObject(response.getBody());
                responseMap.put(Constants.USERNAME, userDetails.getString(Constants.USERNAME));
                responseMap.put(Constants.TOKEN, response.getHeaders().get(Constants.AUTHORIZATION_HEADER).get(0).replace(Constants.BEARER, Constants.EMPTY));
            }
        } catch (Exception err) {
            err.printStackTrace();
        }
        if (responseMap.isEmpty()) {
            throw new BadRequestException(1006);
        }
        return responseMap;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Boolean> getInventoryStatus(RequestDTO requestDTO) {
        Long countryId = requestDTO.getCountryId();
        if (Objects.isNull(countryId)) {
            throw new DataNotAcceptableException(20038);
        }
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserSelectedTenantContextHolder.get();
        Country country = adminApiInterface.getCountryById(token, tenantId, countryId);
        return Map.of(Constants.IS_QUALIPHARM_ENABLED, Objects.isNull(country.getIsQualipharmEnabled()) ? false : country.getIsQualipharmEnabled());
    }


    private String getAdminServiceInfo() {
        String ipInfo = Constants.EMPTY;
        ServiceInstance instance = null;
        try {
            List<ServiceInstance> instanceList = discoveryClient.getInstances(Constants.AUTH_SERVICE);
            if (!instanceList.isEmpty()) {
                instance = instanceList.get(Constants.ZERO);
            }
            if (null != instance) {
                ipInfo = instance.getUri().toString();

            }
        } catch (Exception e) {
            e.getMessage();
        }
        return ipInfo;
    }

    private Classification findOrCreateClassification(String classificationName) {
        Classification classification = classificationRepository.findByNameAndIsDeletedFalse(classificationName);
        if (Objects.isNull(classification)) {
            classification = classificationRepository.save(new Classification((classificationName)));
        }
        return classification;
    }

    private Brand findOrCreateBrand(String brandName) {
        Brand brand = brandRepository.findByNameAndIsDeletedFalse(brandName);
        if (Objects.isNull(brand)) {
            brand = brandRepository.save(new Brand((brandName)));
        }
        return brand;
    }

    private DosageForm findOrCreateDosageForm(String dosageFormName) {
        DosageForm dosageForm = dosageFormRepository.findByNameAndIsDeletedFalse(dosageFormName);
        if (Objects.isNull(dosageForm)) {
            dosageForm = dosageFormRepository.save(new DosageForm((dosageFormName)));
        }
        return dosageForm;
    }

    private CountryClassification findOrCreateCountryClassification(Long countryId, Classification classification) {
        CountryClassification countryClassification = countryClassificationRepository.findByCountryIdAndClassificationIdAndIsDeletedFalse(countryId, classification.getId());
        if (Objects.isNull(countryClassification)) {
            countryClassification = countryClassificationRepository.save(new CountryClassification(countryId, classification));
        }
        return countryClassification;
    }

    private ClassificationBrand findOrCreateCountryClassificationBrand(Long countryId, Long classificationId, Brand brand) {
        ClassificationBrand classificationBrand = classificationBrandRepository
                .findByCountryIdAndClassificationIdAndBrandIdAndIsDeletedFalse(countryId, classificationId, brand.getId());
        if (Objects.isNull(classificationBrand)) {
            classificationBrand = classificationBrandRepository.save(new ClassificationBrand(countryId, classificationId, brand));
        }
        return classificationBrand;
    }

    private String getHashedPassword(String password) {
        SecretKeySpec keySpec = new SecretKeySpec(cryptoSecretKey.getBytes(), Constants.SHA_512);
        Mac mac = null;
        try {
            mac = Mac.getInstance(Constants.SHA_512);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
        try {
            mac.init(keySpec);
        } catch (InvalidKeyException e) {
            throw new RuntimeException(e);
        }
        return toHexString(mac.doFinal(password.getBytes()));
    }

    private String toHexString(byte[] bytes) {
        Formatter formatter = new Formatter();
        for (byte b : bytes) {
            formatter.format(Constants.HEXA_FORMATTER, b);
        }
        return formatter.toString();
    }
}
