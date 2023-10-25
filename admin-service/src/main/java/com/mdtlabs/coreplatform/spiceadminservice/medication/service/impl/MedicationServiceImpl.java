package com.mdtlabs.coreplatform.spiceadminservice.medication.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import feign.FeignException;
import org.apache.commons.lang.StringUtils;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.FieldConstants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.Medication;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.Pagination;
import com.mdtlabs.coreplatform.spiceadminservice.QualipharmApiInterface;
import com.mdtlabs.coreplatform.spiceadminservice.medication.repository.MedicationRepository;
import com.mdtlabs.coreplatform.spiceadminservice.medication.service.MedicationService;

/**
 * <p>
 * This class implements the MedicationService interface and contains actual
 * business logic to perform operations on medication entities.
 * </p>
 *
 * @author Niraimathi created on Jun 30, 2022
 */
@Service
public class MedicationServiceImpl implements MedicationService {

    @Value("${app.qualipharmUrl}")
    private String qualipharmUrl;

    @Value("${app.qualipharmUsername}")
    private String qualipharmUsername;

    @Value("${app.qualipharmPassword}")
    private String qualipharmPassword;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private QualipharmApiInterface qualipharmApiInterface;

    @Autowired
    private MedicationRepository medicationRepository;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    public List<Medication> addMedication(List<Medication> medications) {
        Set<Medication> medicationSet = new HashSet<>(medications);
        if (medications.size() != medicationSet.size()) {
            throw new DataNotAcceptableException(12013);
        }
        if (medicationSet.stream().anyMatch(medication -> Objects.isNull(medication.getTenantId()))) {
            throw new DataNotAcceptableException(1005);
        }
        List<String> medicationNames = new ArrayList<>();
        medicationSet.forEach(medication -> {
            try {
                validateMedication(medication);
                medicationRepository.save(medication);
            } catch (DataNotAcceptableException | DataConflictException e) {
                medicationNames.add(medication.getMedicationName());
                Logger.logError(e.getMessage(), e);
            }});
        if (Constants.ZERO < medicationNames.size()) {
            String failedMedications = String.join(",", medicationNames);
            throw new DataConflictException(12009, failedMedications);
        }
        boolean isQualipharmEnabled = !medications.isEmpty() &&  medications.get(0).getIsQualipharmEnabled();
        if (isQualipharmEnabled) {
            medicationSet.stream().forEach(medication -> medication.setProductNumber(UUID.randomUUID().toString()));
            createMedicationInQualipharm(medicationSet);
        }
        return medications;
    }

    /**
     * {@inheritDoc}
     */
    public Medication updateMedication(Medication medication) {
        validateMedication(medication);
        Medication existingMedication = medicationRepository.getMedicationByIdAndIsDeletedAndTenantIdAndIsActiveTrue(
            medication.getId(), false, medication.getTenantId());

        if (Objects.isNull(existingMedication)) {
            throw new DataNotFoundException(12008);
        }
        if (!(existingMedication.getMedicationName()).equals(medication.getMedicationName())) {
            throw new DataNotAcceptableException(12015);
        }
        if (!Objects.equals((existingMedication.getCountryId()), (medication.getCountryId()))) {
            throw new DataNotAcceptableException(12010);
        }
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        medication.setCreatedBy(null);
        medication.setUpdatedBy(null);
        mapper.map(medication, existingMedication);
        return medicationRepository.save(existingMedication);
    }

    /**
     * {@inheritDoc }
     */
    public Boolean validateMedication(Medication medication) {
        if (Objects.isNull(medication.getTenantId())) {
            throw new DataNotAcceptableException(1005);
        }
        if (Objects.isNull(medication.getClassificationId()) && Objects.isNull(medication.getBrandId())
            && Objects.isNull(medication.getDosageFormId()) && Objects.isNull(medication.getMedicationName())
            && Objects.isNull(medication.getCountryId())) {
            throw new DataNotAcceptableException(12014);
        }
        Medication medicationCountryDetail = medicationRepository.getMedicationByFieldsAndTenantId(
            medication.getClassificationId(), medication.getBrandId(), medication.getDosageFormId(),
            medication.getCountryId(), medication.getMedicationName(), medication.getTenantId());
        
        if(Objects.isNull(medicationCountryDetail)) {
            medicationCountryDetail = medicationRepository.getMedicationByNameAndCategory(
                medication.getMedicationName(), medication.getCategory().getId().toString());
        }

        if (!Objects.isNull(medicationCountryDetail)
            && !Objects.equals(medication.getId(), medicationCountryDetail.getId())) {
            throw new DataConflictException(12009, medication.getMedicationName());
        }
        return Objects.isNull(medicationCountryDetail)
            || (Objects.equals(medication.getId(), medicationCountryDetail.getId()));
    }

    /**
     * {@inheritDoc}
     */
    public Medication getMedicationById(RequestDTO requestDto) {
        if (Objects.isNull(requestDto.getId()) || Objects.isNull(requestDto.getTenantId())) {
            throw new DataNotAcceptableException(12012);
        }
        Medication medication = medicationRepository.findByIdAndIsDeletedFalseAndTenantId(requestDto.getId(),
            requestDto.getTenantId());
        if (Objects.isNull(medication)) {
            throw new DataNotFoundException(12008);
        }
        return medication;
    }

    /**
     * {@inheritDoc}
     */
    public Medication getMedicationByName(RequestDTO requestDto) {
        if (StringUtils.isEmpty(requestDto.getName())) {
            throw new DataNotAcceptableException(12019);
        }
        Medication medication = medicationRepository.findByMedicationNameAndIsDeletedFalse(requestDto.getName());
        if (Objects.isNull(medication)) {
            throw new DataNotFoundException(12016);
        }
        return medication;
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, Object> getAllMedications(RequestDTO requestObject) {
        if (Objects.isNull(requestObject.getCountryId())) {
            throw new DataNotAcceptableException(1001);
        }
        if (Objects.isNull(requestObject.getTenantId())) {
            throw new DataNotAcceptableException(1005);
        }
        Map<String, Object> responseMap = new HashMap<>();
        String searchTerm = requestObject.getSearchTerm();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.REGEX_SEARCH_PATTERN)) {
            return Map.of(Constants.TOTAL_COUNT, Constants.ZERO, Constants.MEDICATION_LIST, new ArrayList<>());
        }
        String sortField = Objects.isNull(requestObject.getSortField()) || requestObject.getSortField().isBlank()
            ? FieldConstants.UPDATED_AT : requestObject.getSortField();
        Pageable pageable = Pagination.setPagination(requestObject.getSkip(), requestObject.getLimit(), sortField,
            requestObject.isSortByAsc());
        Page<Medication> medications = medicationRepository.getAllMedications(searchTerm,
            requestObject.getCountryId(), requestObject.getTenantId(), pageable);
        responseMap.put(Constants.MEDICATION_LIST, medications.stream().toList());
        responseMap.put(Constants.TOTAL_COUNT, medications.getTotalElements());
        return responseMap;
    }

    /**
     * {@inheritDoc}
     */
    public Boolean deleteMedicationById(RequestDTO requestDto) {
        Medication medication = getMedicationById(requestDto);
        medication.setDeleted(Constants.BOOLEAN_TRUE);
        return (null != medicationRepository.save(medication));
    }

    /**
     * {@inheritDoc}
     */
    public List<Medication> searchMedications(RequestDTO requestObject) {
        String searchTerm = requestObject.getSearchTerm();
        boolean isQualipharmEnabledSite = !Objects.isNull(requestObject.getIsQualipharmEnabledSite()) && requestObject.getIsQualipharmEnabledSite();
        if (Objects.isNull(searchTerm) || 0 == searchTerm.length()) {
            throw new DataNotAcceptableException(18008);
        }
        return medicationRepository.searchMedications(requestObject.getSearchTerm(),
                UserContextHolder.getUserDto().getCountry().getId(), isQualipharmEnabledSite ? true : null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Medication getOtherMedication(long countryId) {
        return medicationRepository.getOtherMedication(countryId, Constants.OTHER,
                Constants.OTHER, Constants.OTHER, Constants.OTHER);
    }

    private void createMedicationInQualipharm(Set<Medication> medications) {
        try {
            String accessToken = getQualiPharmAccessToken();
            medications.stream().forEach(medication -> {
                Map<String, String> requestMap = new HashMap<>();
                requestMap.put(Constants.PRODUCT_NAME, medication.getMedicationName());
                requestMap.put(Constants.PRODUCT_NUMBER, medication.getProductNumber());
                requestMap.put(Constants.BRAND_NAME, medication.getBrandName());
                requestMap.put(Constants.DOSAGE_FORM, medication.getDosageFormName());
                requestMap.put(Constants.CLASSIFICATION, medication.getClassificationName());
                qualipharmApiInterface.createProduct(Constants.BEARER + accessToken, requestMap);
            });
        } catch (FeignException exp) {
            if (exp.status() == 401) {
                Logger.logInfo("Qualipharm token expired");
                try {
                    redisTemplate.delete(Constants.QUALIPHARM_ACCESS_TOKEN);
                } catch (Exception exception) {
                    Logger.logError(exception.getMessage(), exception);
                }
                createMedicationInQualipharm(medications);
            } else {
                Logger.logInfo(exp.getMessage());
            }
        }
    }

    private String getQualiPharmAccessToken() {
        String accessToken = null;
        try {
            accessToken = redisTemplate.opsForValue().get(Constants.QUALIPHARM_ACCESS_TOKEN);
            if (Objects.isNull(accessToken)) {
                Map<String, String> requestMap = new HashMap<>();
                requestMap.put(Constants.USERNAME, qualipharmUsername);
                requestMap.put(Constants.PASSWORD, qualipharmPassword);
                Map<String, Object>  qualipharmResponse = qualipharmApiInterface.loginQualipharm(requestMap);
                accessToken = qualipharmResponse.get(Constants.TOKEN).toString();
                redisTemplate.opsForValue().append(Constants.QUALIPHARM_ACCESS_TOKEN, accessToken);

            }
        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
            Logger.logInfo(exception.getMessage());
            throw new BadRequestException(20037);
        }
        return accessToken;
    }
}
