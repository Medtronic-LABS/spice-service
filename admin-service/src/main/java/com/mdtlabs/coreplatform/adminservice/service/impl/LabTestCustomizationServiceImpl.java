package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.model.dto.LabTestCustomizationDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.LabTestCustomization;
import com.mdtlabs.coreplatform.adminservice.repository.LabTestCustomizationRepository;
import com.mdtlabs.coreplatform.adminservice.service.LabTestCustomizationService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.Pagination;

/**
 * <p>
 * This class implements the operations that can be performed on LabTestCustomization.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Jun 20, 2024
 */
@Service
public class LabTestCustomizationServiceImpl implements LabTestCustomizationService {

    @Autowired
    private LabTestCustomizationRepository labTestCustomizationRepository;

    @Autowired
    private FhirServiceApiInterface fhirServiceApiInterface;

    private ModelMapper mapper = new ModelMapper();

    /**
     * {@inheritDoc}
     */
    public LabTestCustomizationDTO createLabTestCustomization(LabTestCustomizationDTO labTestCustomizationDTO) {
        if (Objects.nonNull(labTestCustomizationRepository.findByUniqueNameAndCountryIdAndIsDeletedFalseAndIsActiveTrue(labTestCustomizationDTO.getUniqueName(), labTestCustomizationDTO.getCountryId()))) {
            throw new DataNotAcceptableException(12009, String.valueOf(labTestCustomizationDTO.getUniqueName()));
        }
        LabTestCustomization labTestCustomization = mapper.map(labTestCustomizationDTO, LabTestCustomization.class);
        return mapper.map(labTestCustomizationRepository.save(labTestCustomization), LabTestCustomizationDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public LabTestCustomizationDTO getLabTestCustomization(SearchRequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getId())) {
            throw new DataNotFoundException(1002);
        }
        LabTestCustomization labTestCustomization =
                labTestCustomizationRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(requestDTO.getId());
        if (Objects.isNull(labTestCustomization)) {
            throw new DataNotFoundException(1010);
        }
        return mapper.map(labTestCustomization, LabTestCustomizationDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public LabTestCustomizationDTO getLabTestCustomizationByUniqueName(SearchRequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getName())) {
            throw new DataNotFoundException(1004);
        }
        LabTestCustomization labTestCustomization =
                labTestCustomizationRepository.findByUniqueNameAndCountryIdAndIsDeletedFalseAndIsActiveTrue(requestDTO.getName(), requestDTO.getCountryId());
        if (Objects.isNull(labTestCustomization)) {
            throw new DataNotFoundException(1010);
        }
        return mapper.map(labTestCustomization, LabTestCustomizationDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public ResponseListDTO<LabTestCustomizationDTO> listLabTestCustomization(SearchRequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getCountryId())) {
            throw new DataNotFoundException(1001);
        }
        if (Objects.equals(requestDTO.getLimit(), Constants.ZERO)) {
            requestDTO.setLimit(10);
        }
        ResponseListDTO<LabTestCustomizationDTO> response = new ResponseListDTO<>();
        Pageable pageable = Pagination.setPagination(requestDTO.getSkip(),
                requestDTO.getLimit(),
                Constants.UPDATED_AT,
                Constants.BOOLEAN_FALSE);
        Page<LabTestCustomization> labTestCustomizations =
                labTestCustomizationRepository.findAllByName(requestDTO.getSearchTerm(),
                        requestDTO.getCountryId(),
                        pageable);
        if (!Objects.isNull(labTestCustomizations) && !labTestCustomizations.isEmpty()) {
            List<LabTestCustomizationDTO> labTestCustomizationDTOS = mapper.map(labTestCustomizations.stream().toList(),
                    new TypeToken<List<LabTestCustomizationDTO>>() {
                    }.getType());
            labTestCustomizationDTOS.forEach(labTestCustomizationDTO -> {
                labTestCustomizationDTO.setFormInput(null);
            });
            response.setData(labTestCustomizationDTOS);
            response.setTotalCount(labTestCustomizations.getTotalElements());
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    public LabTestCustomizationDTO updateLabTestCustomization(LabTestCustomizationDTO labTestCustomizationDTO) {
        if (Objects.isNull(labTestCustomizationDTO.getId())) {
            throw new DataNotFoundException(1002);
        }
        LabTestCustomization existingLabTestCustomization =
                labTestCustomizationRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(labTestCustomizationDTO.getId());
        if (Objects.isNull(existingLabTestCustomization)) {
            throw new DataNotAcceptableException(12009, String.valueOf(labTestCustomizationDTO.getId()));
        }
        LabTestCustomization labTestCustomization = mapper.map(labTestCustomizationDTO, LabTestCustomization.class);
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        mapper.map(labTestCustomization, existingLabTestCustomization);
        return mapper.map(labTestCustomizationRepository.save(existingLabTestCustomization),
                LabTestCustomizationDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public void deleteLabTestCustomization(SearchRequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getId())) {
            throw new DataNotFoundException(1002);
        }
        LabTestCustomization labTestCustomization =
                labTestCustomizationRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(requestDTO.getId());
        if (Objects.isNull(labTestCustomization)) {
            throw new DataNotFoundException(1010);
        }
        labTestCustomization.setDeleted(true);
        labTestCustomization.setActive(false);
        labTestCustomizationRepository.save(labTestCustomization);
    }

    /**
     * {@inheritDoc}
     */
    public List<String> getAllFhirResources() {
        return fhirServiceApiInterface.getAllFhirResources(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient());
    }

    /**
     * {@inheritDoc}
     */
    public List<Map<String, String>> getKeysForFhirResource(String resource) {
        return fhirServiceApiInterface.getKeysForFhirResource(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), resource);
    }

}
