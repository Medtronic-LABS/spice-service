package com.mdtlabs.coreplatform.adminservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.service.impl.DivisionServiceImpl;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;

@ExtendWith(MockitoExtension.class)
class DivisionServiceTest {

    @InjectMocks
    private DivisionServiceImpl divisionService;

    @Mock
    private DivisionRepository divisionRepository;

    @Mock
    private ModelMapper modelMapper;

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
}
