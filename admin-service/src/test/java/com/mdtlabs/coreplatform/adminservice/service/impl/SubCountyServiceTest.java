package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.util.ArrayList;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.adminservice.repository.SubCountyRepository;

@ExtendWith(MockitoExtension.class)
class SubCountyServiceTest {

    @InjectMocks
    private SubCountyServiceImpl subCountyService;

    @Mock
    private SubCountyRepository subCountyRepository;

    @Test
    void getSubCountyCountByCountryIdsReturnsNonEmptyListForValidIds() {
        List<Long> countryIds = List.of(1L, 2L);
        List<Map<String, Object>> expectedResults = List.of(
                Map.of("countryId", 1L, "count", 5),
                Map.of("countryId", 2L, "count", 3)
        );
        when(subCountyRepository.getSubCountyCountByCountryIds(countryIds, true)).thenReturn(expectedResults);

        List<Map<String, Object>> results = subCountyService.getSubCountyCountByCountryIds(countryIds, true);

        assertNotNull(results);
        assertFalse(results.isEmpty());
        assertEquals(2, results.size());
    }

    @Test
    void getSubCountyCountByCountryIdsReturnsEmptyListForInvalidIds() {
        List<Long> countryIds = List.of(99L, 100L);
        when(subCountyRepository.getSubCountyCountByCountryIds(countryIds, true)).thenReturn(Collections.emptyList());

        List<Map<String, Object>> results = subCountyService.getSubCountyCountByCountryIds(countryIds, true);

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void getSubCountyCountByCountryIdsReturnsEmptyListWhenNoIdsProvided() {
        when(subCountyRepository.getSubCountyCountByCountryIds(Collections.emptyList(), true)).thenReturn(Collections.emptyList());

        List<Map<String, Object>> results = subCountyService.getSubCountyCountByCountryIds(Collections.emptyList(), true);

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void getSubCountyCountByCountryIdsReturnsEmptyListForNullIsActive() {
        List<Long> countryIds = List.of(1L, 2L);
        when(subCountyRepository.getSubCountyCountByCountryIds(countryIds, null)).thenReturn(Collections.emptyList());

        List<Map<String, Object>> results = subCountyService.getSubCountyCountByCountryIds(countryIds, null);

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void getSubCountyCountForNullCountryIds() {
        when(subCountyRepository.getSubCountyCountByCountryIds(null, true)).thenReturn(new ArrayList<>());

        List<Map<String, Object>> results = subCountyService.getSubCountyCountByCountryIds(null, true);

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }
}