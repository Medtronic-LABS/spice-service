package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.MedicationDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.adminservice.repository.MedicationRepository;
import com.mdtlabs.coreplatform.adminservice.service.MedicationService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * <p>
 * This service class contain all the business logic for medication module and
 * perform all the medication operation here.
 * </p>
 *
 * @author Karthick M created on Dec 30, 2023
 */
@Service
public class MedicationServiceImpl implements MedicationService {
    
   
    @Autowired
    private MedicationRepository medicationRepository;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    public List<Medication> createMedication(List<MedicationDTO> request) {
        Set<MedicationDTO> medicationSet = new HashSet<>(request);
                if (request.size() != medicationSet.size()) {
            throw new DataNotAcceptableException(12013);
        }
        if (medicationSet.stream().anyMatch(medication -> Objects.isNull(medication.getTenantId()))) {
            throw new DataNotAcceptableException(1005);
        }
        List<String> medicationNames = new ArrayList<>();
        medicationSet.forEach(medication -> {
            try {
                validateMedication(medication);
            } catch (DataNotAcceptableException | DataConflictException e) {
                medicationNames.add(medication.getName());
                Logger.logError(e.getMessage(), e);
            }});
        if (Constants.ZERO < medicationNames.size()) {
            String failedMedications = String.join(",", medicationNames);
            throw new DataConflictException(12009, failedMedications);
        }
        List<Medication> medications = mapper.map(request, new TypeToken<List<Medication>>() {}.getType());
        return medicationRepository.saveAll(medications);
    }

    /**
     * {@inheritDoc}
     */
    public Medication updateMedication(MedicationDTO medication) {
        validateMedication(medication);
        Medication existingMedication = medicationRepository.findByIdAndIsDeletedFalseAndTenantId(
            medication.getId(),medication.getTenantId());

        if (Objects.isNull(existingMedication)) {
            throw new DataNotFoundException(12008);
        }
        if (!(existingMedication.getName()).equals(medication.getName())) {
            throw new DataNotAcceptableException(12015);
        }
        if (!Objects.equals((existingMedication.getCountryId()), (medication.getCountryId()))) {
            throw new DataNotAcceptableException(12010);
        }
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        mapper.map(medication, existingMedication);
        return medicationRepository.save(existingMedication);
    }

    /**
     * {@inheritDoc }
     */
    public Boolean validateMedication(MedicationDTO medication) {
        if (Objects.isNull(medication.getTenantId())) {
            throw new DataNotAcceptableException(1005);
        }
        if (Objects.isNull(medication.getClassificationId()) && Objects.isNull(medication.getBrandId())
            && Objects.isNull(medication.getDosageFormId()) && Objects.isNull(medication.getName())
            && Objects.isNull(medication.getCountryId())) {
            throw new DataNotAcceptableException(12014);
        }
        Medication medicationCountryDetail = medicationRepository.getMedicationByMandatoryFields(
            medication.getClassificationId(), medication.getBrandId(), medication.getDosageFormId(),
            medication.getCountryId(), medication.getName(), medication.getTenantId());

        if (!Objects.isNull(medicationCountryDetail)
            && !Objects.equals(medication.getId(), medicationCountryDetail.getId())) {
            throw new DataConflictException(12009, medication.getName());
        }
        return Objects.isNull(medicationCountryDetail)
            || (Objects.equals(medication.getId(), medicationCountryDetail.getId()));
    }

    /**
     * {@inheritDoc}
     */
    public Medication getMedicationById(SearchRequestDTO requestDto) {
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
    public Medication getMedicationByName(SearchRequestDTO requestDto) {
        if (StringUtils.isEmpty(requestDto.getName())) {
            throw new DataNotAcceptableException(12019);
        }
        Medication medication = medicationRepository.findByNameAndIsDeletedFalse(requestDto.getName());
        if (Objects.isNull(medication)) {
            throw new DataNotFoundException(12016);
        }
        return medication;
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<MedicationDTO> getAllMedications(SearchRequestDTO requestObject) {
        ResponseListDTO<MedicationDTO> response = new ResponseListDTO<>();
        if (Objects.isNull(requestObject.getCountryId())) {
            throw new DataNotAcceptableException(1001);
        }
        if (Objects.isNull(requestObject.getTenantId())) {
            throw new DataNotAcceptableException(1005);
        }
        String searchTerm = requestObject.getSearchTerm();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.REGEX_SEARCH_PATTERN)) {
            return response;
        }
        Pageable pageable = Pagination.setPagination(requestObject.getSkip(), requestObject.getLimit(), FieldConstants.SORT_UPDATED_AT,
            false);
        Page<Medication> medications = medicationRepository.getAllMedications(searchTerm,
            requestObject.getCountryId(), requestObject.getTenantId(), pageable);
        if (!Objects.isNull(medications) && !medications.isEmpty()) {
            response = new ResponseListDTO<>(mapper.map(medications.stream().toList(), new TypeToken<List<MedicationDTO>>() {}.getType()) , medications.getTotalElements());
        }
        
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public Boolean deleteMedicationById(SearchRequestDTO requestDto) {
        Medication medication = getMedicationById(requestDto);
        medication.setDeleted(Constants.BOOLEAN_TRUE);
        return (null != medicationRepository.save(medication));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Medication getOtherMedication(long countryId) {
        return medicationRepository.getOtherMedication(countryId, Constants.OTHER,
                Constants.OTHER, Constants.OTHER, Constants.OTHER);
    }
}
