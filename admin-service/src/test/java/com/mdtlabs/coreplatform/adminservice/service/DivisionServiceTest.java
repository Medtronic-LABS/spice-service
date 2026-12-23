package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;

import com.mdtlabs.coreplatform.adminservice.model.dto.DivisionDTO;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.service.impl.DivisionServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;

@ExtendWith(MockitoExtension.class)
class DivisionServiceTest {

    @InjectMocks
    private DivisionServiceImpl divisionService;

    @Mock
    private DivisionRepository divisionRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private DistrictRepository districtRepository;

    @Test
    void getDivisionsReturnsFilteredListWhenCountryIdProvided() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        searchRequestDTO.setCountryId(1L);
        List<Division> divisions = List.of(new Division());
        List<DivisionDTO> divisionDTOs = List.of(new DivisionDTO());

        when(divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(divisions);
        when(modelMapper.map(divisions, new TypeToken<List<DivisionDTO>>() {
        }.getType())).thenReturn(divisionDTOs);

        ResponseListDTO<DivisionDTO> response = divisionService.getDivisions(searchRequestDTO);

        assertNotNull(response);
        assertEquals(1L, response.getTotalCount());
        assertEquals(divisionDTOs, response.getData());
        verify(divisionRepository).findByCountryIdAndIsDeletedFalseAndIsActiveTrue(1L);
    }

    @Test
    void getDivisionsReturnsAllActiveListWhenCountryIdIsNull() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        List<Division> divisions = List.of(new Division(), new Division());
        List<DivisionDTO> divisionDTOs = List.of(new DivisionDTO(), new DivisionDTO());

        when(divisionRepository.findByIsDeletedFalseAndIsActiveTrue()).thenReturn(divisions);
        when(modelMapper.map(divisions, new TypeToken<List<DivisionDTO>>() {
        }.getType())).thenReturn(divisionDTOs);

        ResponseListDTO<DivisionDTO> response = divisionService.getDivisions(searchRequestDTO);

        assertNotNull(response);
        assertEquals(2L, response.getTotalCount());
        assertEquals(divisionDTOs, response.getData());
        verify(divisionRepository).findByIsDeletedFalseAndIsActiveTrue();
    }

    @Test
    void getDivisionsReturnsEmptyResponseWhenNoDataForCountryFilter() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        searchRequestDTO.setCountryId(2L);

        when(divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(2L)).thenReturn(new ArrayList<>());

        ResponseListDTO<DivisionDTO> response = divisionService.getDivisions(searchRequestDTO);

        assertNotNull(response);
        assertEquals(0L, response.getTotalCount());
        assertNotNull(response.getData());
        assertEquals(0, response.getData().size());
        verify(divisionRepository).findByCountryIdAndIsDeletedFalseAndIsActiveTrue(2L);
    }

    // UHIS-3796: a DISTRICT-scoped user (DSO, HO, DM) sees only the divisions that contain its assigned districts.

    private static Division division(Long id) {
        Division division = new Division();
        division.setId(id);
        return division;
    }

    private static District district(Long id, Long divisionId) {
        District district = new District();
        district.setId(id);
        district.setDivisionId(divisionId);
        return district;
    }

    @Test
    void getDivisionsReturnsOnlyDivisionsOfAssignedDistrictsForDistrictScopedUser() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        searchRequestDTO.setCountryId(1L);
        Division dhaka = division(1L);
        Division chattogram = division(2L);
        Division rajshahi = division(3L);
        List<DivisionDTO> divisionDTOs = List.of(new DivisionDTO(), new DivisionDTO());
        List<District> assignedDistricts = List.of(district(10L, 1L), district(20L, 2L), district(21L, 2L));

        when(divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(1L))
                .thenReturn(List.of(dhaka, chattogram, rajshahi));
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of(10L, 20L, 21L)));
        when(districtRepository.findAllById(List.of(10L, 20L, 21L))).thenReturn(assignedDistricts);
        when(modelMapper.map(List.of(dhaka, chattogram), new TypeToken<List<DivisionDTO>>() {
        }.getType())).thenReturn(divisionDTOs);

        ResponseListDTO<DivisionDTO> response = divisionService.getDivisions(searchRequestDTO);

        assertEquals(2L, response.getTotalCount());
        assertEquals(divisionDTOs, response.getData());
    }

    @Test
    void getDivisionsReturnsEmptyForDistrictScopedUserWithNoDistricts() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        searchRequestDTO.setCountryId(1L);

        when(divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(List.of(division(1L)));
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.districtScoped(List.of()));

        ResponseListDTO<DivisionDTO> response = divisionService.getDivisions(searchRequestDTO);

        assertEquals(0L, response.getTotalCount());
        assertEquals(List.of(), response.getData());
        verify(districtRepository, never()).findAllById(any());
    }

    @Test
    void getDivisionsReturnsFullListForUnrestrictedUser() {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        searchRequestDTO.setCountryId(1L);
        List<Division> divisions = List.of(division(1L), division(2L));
        List<DivisionDTO> divisionDTOs = List.of(new DivisionDTO(), new DivisionDTO());

        when(divisionRepository.findByCountryIdAndIsDeletedFalseAndIsActiveTrue(1L)).thenReturn(divisions);
        when(geoScopeService.resolveForCurrentUser()).thenReturn(GeoScope.unrestricted());
        when(modelMapper.map(divisions, new TypeToken<List<DivisionDTO>>() {
        }.getType())).thenReturn(divisionDTOs);

        ResponseListDTO<DivisionDTO> response = divisionService.getDivisions(searchRequestDTO);

        assertEquals(2L, response.getTotalCount());
        verify(districtRepository, never()).findAllById(any());
    }
}
