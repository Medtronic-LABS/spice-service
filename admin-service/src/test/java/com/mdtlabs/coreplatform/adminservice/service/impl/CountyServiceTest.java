package com.mdtlabs.coreplatform.adminservice.service.impl;


import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;

@ExtendWith(MockitoExtension.class)
class DistrictServiceTest {

    @InjectMocks
    private DistrictServiceImpl districtService;

    @Mock
    private DistrictRepository districtRepository;

    @Test
    void getDistrictCountByCountryIdsReturnsNonEmptyListForValidIds() {
        //given
        List<Long> countryIds = List.of(1L, 2L);
        List<Map<String, Object>> expectedResults = List.of(
                Map.of("countryId", 1L, "count", 5),
                Map.of("countryId", 2L, "count", 3)
        );

        //when
        when(districtRepository.getDistrictCountByCountryIds(countryIds, true)).thenReturn(expectedResults);

        //then
        List<Map<String, Object>> results = districtService.getDistrictCountByCountryIds(countryIds, true);
        assertNotNull(results);
        assertFalse(results.isEmpty());
        assertEquals(2, results.size());
    }

    @Test
    void getDistrictCountByCountryIdsReturnsEmptyListForInvalidIds() {
        //given
        List<Long> countryIds = List.of(99L, 100L);

        //when
        when(districtRepository.getDistrictCountByCountryIds(countryIds, true)).thenReturn(Collections.emptyList());

        //then
        List<Map<String, Object>> results = districtService.getDistrictCountByCountryIds(countryIds, true);
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void getDistrictCountByCountryIdsHandlesInactiveDistricts() {
        //given
        List<Long> countryIds = List.of(1L);

        //when
        when(districtRepository.getDistrictCountByCountryIds(countryIds, false)).thenReturn(Collections.emptyList());

        //then
        List<Map<String, Object>> results = districtService.getDistrictCountByCountryIds(countryIds, false);
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }
}