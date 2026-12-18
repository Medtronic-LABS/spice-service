package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.adminservice.model.dto.DivisionDTO;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.service.DivisionService;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;

/**
 * Service implementation for division list retrieval.
 */
@Service
public class DivisionServiceImpl implements DivisionService {

    private final DivisionRepository divisionRepository;
    private final ModelMapper modelMapper;
    private final GeoScopeService geoScopeService;
    private final DistrictRepository districtRepository;

    public DivisionServiceImpl(DivisionRepository divisionRepository, ModelMapper modelMapper,
            GeoScopeService geoScopeService, DistrictRepository districtRepository) {
        this.divisionRepository = divisionRepository;
        this.modelMapper = modelMapper;
        this.geoScopeService = geoScopeService;
        this.districtRepository = districtRepository;
    }

    /**
     * {@inheritDoc}
     * <p>
     * A {@code DISTRICT}-scoped user (DSO, HO, Divisional Manager) gets only the divisions that contain its
     * assigned districts, and none when it has no districts. Divisions saved on the user are not read: Division
     * grants no access (UHIS-3796). Other users get the full list, as before.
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
        divisions = filterToCurrentUserDistricts(divisions);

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

    private List<Division> filterToCurrentUserDistricts(List<Division> divisions) {
        GeoScope scope = geoScopeService.resolveForCurrentUser();
        if (Objects.isNull(scope) || !scope.isDistrictScoped()) {
            return divisions;
        }
        if (scope.hasNoAccess()) {
            return List.of();
        }
        Set<Long> divisionIds = districtRepository.findAllById(scope.getDistrictIds()).stream()
                .map(District::getDivisionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return divisions.stream().filter(division -> divisionIds.contains(division.getId())).toList();
    }
}
