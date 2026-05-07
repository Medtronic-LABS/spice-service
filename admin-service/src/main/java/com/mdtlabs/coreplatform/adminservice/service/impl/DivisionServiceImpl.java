package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.DivisionDTO;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.service.DivisionService;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;

/**
 * Service implementation for division list retrieval.
 */
@Service
public class DivisionServiceImpl implements DivisionService {

    private final DivisionRepository divisionRepository;
    private final ModelMapper modelMapper;

    public DivisionServiceImpl(DivisionRepository divisionRepository, ModelMapper modelMapper) {
        this.divisionRepository = divisionRepository;
        this.modelMapper = modelMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseListDTO<DivisionDTO> getDivisions(SearchRequestDTO searchRequestDTO) {
        Logger.logInfo("Get division list");
        List<Division> divisions;
        // Divisions are a bounded, small master-data set, so this endpoint intentionally returns all matches without pagination.
        if (Objects.nonNull(searchRequestDTO.getCountryId())) {
            divisions = divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(searchRequestDTO.getCountryId());
        } else {
            divisions = divisionRepository.findByIsDeletedFalseAndIsActiveTrue();
        }

        List<DivisionDTO> divisionDTOs = new ArrayList<>();
        if (!divisions.isEmpty()) {
            divisionDTOs = modelMapper.map(divisions, new TypeToken<List<DivisionDTO>>() {
            }.getType());
        }
        ResponseListDTO<DivisionDTO> response = new ResponseListDTO<>();
        response.setData(divisionDTOs);
        // For this non-paginated endpoint, totalCount is the size of the returned list.
        response.setTotalCount((long) divisionDTOs.size());
        return response;
    }
}
