package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.MedicationDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Classification;
import com.mdtlabs.coreplatform.adminservice.model.entity.DosageForm;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.adminservice.repository.ClassificationRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DosageFormRepository;
import com.mdtlabs.coreplatform.adminservice.repository.MedicationRepository;
import com.mdtlabs.coreplatform.adminservice.service.MedicationService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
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

    @Autowired
    private ClassificationRepository classificationRepository;

    @Autowired
    private DosageFormRepository dosageFormRepository;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    public List<Medication> createMedication(List<MedicationDTO> request) {
        Set<MedicationDTO> medicationSet = new HashSet<>(request);
                if (request.size() != medicationSet.size()) {
            throw new DataNotAcceptableException(12013);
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
        List<Medication> medications = convertMedicationDTOToMedication(request);
        return medicationRepository.saveAll(medications);
    }

    /**
     * {@inheritDoc}
     */
    public Medication updateMedication(MedicationDTO medication) {
        validateMedication(medication);
        Medication existingMedication = medicationRepository.findByIdAndIsDeletedFalse(
            medication.getId());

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
        Medication s = medicationRepository.save(convertMedication(medication));
        return s;
    }

    /**
     * {@inheritDoc }
     */
    public Boolean validateMedication(MedicationDTO medication) {
        if (Objects.isNull(medication.getClassificationId()) && Objects.isNull(medication.getBrandId())
            && Objects.isNull(medication.getDosageFormId()) && Objects.isNull(medication.getName())
            && Objects.isNull(medication.getCountryId()) && Objects.isNull(medication.getCodeDetails())) {
            throw new DataNotAcceptableException(12014);
        }
        Medication medicationCountryDetail = medicationRepository.getMedicationByMandatoryFields(
            medication.getClassificationId(), medication.getBrandId(), medication.getDosageFormId(),
            medication.getCountryId(), medication.getName());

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
        if (Objects.isNull(requestDto.getId())) {
            throw new DataNotAcceptableException(12012);
        }
        Medication medication = medicationRepository.findByIdAndIsDeletedFalse(requestDto.getId());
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
        String searchTerm = requestObject.getSearchTerm();
        if (!CommonUtil.isValidSearchData(searchTerm, Constants.REGEX_SEARCH_PATTERN)) {
            return response;
        }
        Pageable pageable = Pagination.setPagination(requestObject.getSkip(), requestObject.getLimit(), Constants.UPDATED_AT,
            false);
        Page<Medication> medications = medicationRepository.getAllMedications(searchTerm,
            requestObject.getCountryId(), pageable);
        if (!Objects.isNull(medications) && !medications.isEmpty()) {
            response = new ResponseListDTO<>(convertMedicationToMedicationDTO(medications.stream().toList()), medications.getTotalElements());
        }
        
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public Boolean deleteMedicationById(SearchRequestDTO requestDto) {
        Medication medication = getMedicationById(requestDto);
        medication.setDeleted(Constants.BOOLEAN_TRUE);
        medication.setActive(Constants.BOOLEAN_FALSE);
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

    /**
     * {@inheritDoc}
     */
    public List<Classification> getClassifications(Long countryId) {
        return classificationRepository.getClassifications(countryId);
    }

    /**
     * {@inheritDoc}
     */
    public List<DosageForm> getDosageForms() {
        return dosageFormRepository.findAll();
    }

    /**
     * {@inheritDoc }
     */
    @Override
    public ResponseListDTO<MedicationDTO> searchMedicationByName(SearchRequestDTO requestDTO) {
        String searchTerm = requestDTO.getSearchTerm();
        if (Objects.isNull(searchTerm) || 0 == searchTerm.length()) {
            throw new DataNotAcceptableException(18008);
        }
        List<Medication> medications = medicationRepository.searchMedications(searchTerm, UserContextHolder.getUserDto().getCountry().getId());
        List<MedicationDTO> medicationDTOList = convertMedicationToMedicationDTO(medications);
        return new ResponseListDTO<>(medicationDTOList, Long.valueOf(medicationDTOList.size()));
    }

    /**
     * method to convert medicationDTO to medication object
     *
     * @param medicationDTOs List of medicationDTO
     * @return medication
     *
     */
    private List<Medication> convertMedicationDTOToMedication(List<MedicationDTO> medicationDTOs) {
        List<Medication> medications = new ArrayList<>();
        medicationDTOs.stream().forEach(medicationDTO -> {
            medications.add(convertMedication(medicationDTO));
        });
        return medications;
    }

    /**
     *
     * Convert MedicationDTO object to Medication object.
     *
     * @param medicationDTO medicationDTO
     * @return Medication 
     */
    private Medication convertMedication(MedicationDTO medicationDTO) {
        Medication medication = new Medication();
        medication.setId(medicationDTO.getId());
        medication.setBrandId(medicationDTO.getBrandId());
        medication.setClassificationId(medicationDTO.getClassificationId());
        medication.setName(medicationDTO.getName());
        medication.setDosageFormId(medicationDTO.getDosageFormId());
        medication.setCountryId(medicationDTO.getCountryId());
        medication.setDosageFormName(medicationDTO.getDosageFormName());
        medication.setBrandName(medicationDTO.getBrandName());
        medication.setClassificationName(medicationDTO.getClassificationName());
        medication.setCodes(setCodes(medicationDTO.getCodeDetails(), medicationDTO.getName()));
        return medication;
    }

    /**
     *
     * set the codes details in respective object.
     *
     * @param codeDetails codes object.
     * @param name name of the Medication.
     * @return Medication.Code List of MedicationCodes.
     */
    private List<Medication.Code> setCodes(MedicationDTO.Code codeDetails, String name) {
        List<Medication.Code> codeList = new ArrayList<>();
        List<String> codes = Arrays.asList(codeDetails.getCode().split(","));
        codes.stream().forEach(code -> {
            Medication.Code medicationCode = new Medication.Code();
            medicationCode.setCode(code);
            medicationCode.setSystem(codeDetails.getUrl());
            medicationCode.setDisplay(name);
            codeList.add(medicationCode);
        });
        return codeList;
    }

    /**
     * convert the medication object to the corresponding MedicationDTO object.
     * @param medications List of Medication
     * @return medicationDTOs List of MedicationDTOs
     */
    private List<MedicationDTO> convertMedicationToMedicationDTO(List<Medication> medications) {
        List<MedicationDTO> medicationDTOs = new ArrayList<>();
        medications.stream().forEach(medication -> {
            MedicationDTO medicationDTO =new MedicationDTO();
            medicationDTO.setId(medication.getId());
            medicationDTO.setBrandId(medication.getBrandId());
            medicationDTO.setClassificationId(medication.getClassificationId());
            medicationDTO.setName(medication.getName());
            medicationDTO.setDosageFormId(medication.getDosageFormId());
            medicationDTO.setCountryId(medication.getCountryId());
            medicationDTO.setDosageFormName(medication.getDosageFormName());
            medicationDTO.setBrandName(medication.getBrandName());
            medicationDTO.setClassificationName(medication.getClassificationName());
            medicationDTO.setCodeDetails(Objects.nonNull(medication.getCodes())
                    ? setMedicationCodeDetails(medication.getCodes()): null);
            medicationDTOs.add(medicationDTO);
        });
        return medicationDTOs;
    }

    /**
     * Set Medication CodeDetails for the specific codes in single object.
     * @param codes
     * @return codeDetails
     */
    private MedicationDTO.Code setMedicationCodeDetails(List<Medication.Code> codes) {
        MedicationDTO.Code codeDetails = new MedicationDTO.Code();
        codeDetails.setCode(codes.stream()
                .map(Medication.Code::getCode)
                .collect(Collectors.joining(", ")));
        codeDetails.setUrl(codes.get(0).getSystem());
        return codeDetails;
    }
}
