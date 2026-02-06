package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;

/**
 * <p>
 * The SubVillageServiceImplTest class is a JUnit test class that tests the functionality of the
 * SubVillageServiceImpl class, including code generation, validation, and retrieval methods.
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 05, 2026
 */
@ExtendWith(MockitoExtension.class)
class SubVillageServiceImplTest {

    @InjectMocks
    private SubVillageServiceImpl subVillageService;

    @Mock
    private SubVillageRepository subVillageRepository;

    private SubVillage testSubVillage;
    private Long testVillageId;
    private Long testSubVillageId;

    @BeforeEach
    void setUp() {
        testVillageId = 1L;
        testSubVillageId = 10L;
        
        testSubVillage = new SubVillage();
        testSubVillage.setId(testSubVillageId);
        testSubVillage.setName("Test Sub Village");
        testSubVillage.setCode("V001");
        testSubVillage.setType("Rural");
        testSubVillage.setVillageId(testVillageId);
        testSubVillage.setCountryId(100L);
        testSubVillage.setDistrictId(1000L);
        testSubVillage.setChiefdomId(10000L);
        testSubVillage.setActive(true);
        testSubVillage.setDeleted(false);
    }

    @Test
    void testGetSubVillageDetailsBySubVillageId_Success() {
        // Given
        when(subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(testSubVillageId))
                .thenReturn(testSubVillage);

        // When
        SubVillageDTO result = subVillageService.getSubVillageDetailsBySubVillageId(testSubVillageId);

        // Then
        assertNotNull(result);
        assertEquals(testSubVillageId, result.getId());
        assertEquals("Test Sub Village", result.getName());
        assertEquals("V001", result.getCode());
        assertEquals(testVillageId, result.getVillageId());
    }

    @Test
    void testGetSubVillageDetailsBySubVillageId_NotFound() {
        // Given
        when(subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(testSubVillageId))
                .thenReturn(null);

        // When
        SubVillageDTO result = subVillageService.getSubVillageDetailsBySubVillageId(testSubVillageId);

        // Then
        assertNull(result);
    }

    @Test
    void testGenerateSubVillageCode_NoExistingCodes() {
        // Given
        when(subVillageRepository.findCodesByVillageId(testVillageId))
                .thenReturn(new ArrayList<>());

        // When
        String code = subVillageService.generateSubVillageCode(testVillageId);

        // Then
        assertNotNull(code);
        assertEquals("V001", code);
    }

    @Test
    void testGenerateSubVillageCode_WithExistingCodes() {
        // Given
        List<String> existingCodes = Arrays.asList("V001", "V002", "V003");
        when(subVillageRepository.findCodesByVillageId(testVillageId))
                .thenReturn(existingCodes);

        // When
        String code = subVillageService.generateSubVillageCode(testVillageId);

        // Then
        assertNotNull(code);
        assertEquals("V004", code);
    }

    @Test
    void testGenerateSubVillageCode_WithGapsInSequence() {
        // Given - V001 and V003 exist, V002 is missing
        List<String> existingCodes = Arrays.asList("V001", "V003");
        when(subVillageRepository.findCodesByVillageId(testVillageId))
                .thenReturn(existingCodes);

        // When
        String code = subVillageService.generateSubVillageCode(testVillageId);

        // Then - Should generate V004 (next after highest existing)
        assertNotNull(code);
        assertEquals("V004", code);
    }

    @Test
    void testGenerateSubVillageCode_WithInvalidCodes() {
        // Given - Mix of valid and invalid codes
        List<String> existingCodes = Arrays.asList("V001", "INVALID", "V002", "ABC123");
        when(subVillageRepository.findCodesByVillageId(testVillageId))
                .thenReturn(existingCodes);

        // When
        String code = subVillageService.generateSubVillageCode(testVillageId);

        // Then - Should generate V003 (next after highest valid code V002)
        assertNotNull(code);
        assertEquals("V003", code);
    }

    @Test
    void testGenerateSubVillageCode_NullVillageId() {
        // When/Then
        assertThrows(IllegalArgumentException.class, () -> {
            subVillageService.generateSubVillageCode(null);
        });
    }

    @Test
    void testIsValidSubVillageCode_ValidCode() {
        // When/Then
        assertTrue(subVillageService.isValidSubVillageCode("V001"));
        assertTrue(subVillageService.isValidSubVillageCode("V999"));
        assertTrue(subVillageService.isValidSubVillageCode("A123"));
        assertTrue(subVillageService.isValidSubVillageCode("1234"));
    }

    @Test
    void testIsValidSubVillageCode_InvalidCode() {
        // When/Then
        assertFalse(subVillageService.isValidSubVillageCode(null));
        assertFalse(subVillageService.isValidSubVillageCode(""));
        assertFalse(subVillageService.isValidSubVillageCode("V00")); // Too short
        assertFalse(subVillageService.isValidSubVillageCode("V0001")); // Too long
        assertFalse(subVillageService.isValidSubVillageCode("V-01")); // Invalid character
        assertFalse(subVillageService.isValidSubVillageCode("V 01")); // Space not allowed
    }

    @Test
    void testIsCodeExists_CodeExists() {
        // Given
        when(subVillageRepository.existsByCodeAndVillageId("V001", testVillageId))
                .thenReturn(true);

        // When
        boolean exists = subVillageService.isCodeExists("V001", testVillageId);

        // Then
        assertTrue(exists);
    }

    @Test
    void testIsCodeExists_CodeDoesNotExist() {
        // Given
        when(subVillageRepository.existsByCodeAndVillageId("V999", testVillageId))
                .thenReturn(false);

        // When
        boolean exists = subVillageService.isCodeExists("V999", testVillageId);

        // Then
        assertFalse(exists);
    }

    @Test
    void testIsCodeExists_NullCode() {
        // When
        boolean exists = subVillageService.isCodeExists(null, testVillageId);

        // Then
        assertFalse(exists);
    }

    @Test
    void testIsCodeExists_NullVillageId() {
        // When
        boolean exists = subVillageService.isCodeExists("V001", null);

        // Then
        assertFalse(exists);
    }

    @Test
    void testGenerateSubVillageCode_MaxSequence() {
        // Given - V999 exists (maximum sequence)
        List<String> existingCodes = Arrays.asList("V999");
        when(subVillageRepository.findCodesByVillageId(testVillageId))
                .thenReturn(existingCodes);

        // When/Then
        assertThrows(IllegalStateException.class, () -> {
            subVillageService.generateSubVillageCode(testVillageId);
        });
    }

    @Test
    void testGenerateSubVillageCode_SequentialGeneration() {
        // Given - Generate multiple codes sequentially
        when(subVillageRepository.findCodesByVillageId(testVillageId))
                .thenReturn(new ArrayList<>())
                .thenReturn(Arrays.asList("V001"))
                .thenReturn(Arrays.asList("V001", "V002"));

        // When
        String code1 = subVillageService.generateSubVillageCode(testVillageId);
        String code2 = subVillageService.generateSubVillageCode(testVillageId);
        String code3 = subVillageService.generateSubVillageCode(testVillageId);

        // Then
        assertEquals("V001", code1);
        assertEquals("V002", code2);
        assertEquals("V003", code3);
    }

    @Test
    void testGetSubVillages_WithFilters() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setDistrictId(1000L);
        request.setChiefdomId(10000L);
        request.setVillageId(testVillageId);
        request.setSearchTerm("Test");

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillages(100L, 1000L, 10000L, testVillageId, "Test"))
                .thenReturn(subVillages);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals("Test Sub Village", result.get(0).getName());
    }

    @Test
    void testGetSubVillages_EmptyResult() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        when(subVillageRepository.getSubVillages(100L, null, null, null, null))
                .thenReturn(new ArrayList<>());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillages_NullResult() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        when(subVillageRepository.getSubVillages(null, null, null, null, null))
                .thenReturn(null);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByVillageId_Success() {
        // Given
        String searchTerm = "Test";
        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageId(testVillageId, searchTerm))
                .thenReturn(subVillages);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByVillageId(testVillageId, searchTerm);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals(testVillageId, result.get(0).getVillageId());
    }

    @Test
    void testGetSubVillagesByVillageId_WithNullSearchTerm() {
        // Given
        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageId(testVillageId, null))
                .thenReturn(subVillages);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByVillageId(testVillageId, null);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void testGetSubVillagesByVillageId_EmptyResult() {
        // Given
        when(subVillageRepository.getSubVillagesByVillageId(testVillageId, null))
                .thenReturn(new ArrayList<>());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByVillageId(testVillageId, null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByIds_Success() {
        // Given
        List<Long> ids = Arrays.asList(testSubVillageId, 20L);
        Object[] result1 = new Object[]{testSubVillageId, "Test Sub Village", "V001", "Rural", 
                testVillageId, 100L, 1000L, 10000L, "C001", "D001"};
        Object[] result2 = new Object[]{20L, "Another Sub Village", "V002", "Urban", 
                testVillageId, 100L, 1000L, 10000L, "C001", "D001"};
        List<Object[]> results = Arrays.asList(result1, result2);
        when(subVillageRepository.getSubVillagesByIds(ids))
                .thenReturn(results);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByIds(ids);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals("Test Sub Village", result.get(0).getName());
        assertEquals("V001", result.get(0).getCode());
        assertEquals("C001", result.get(0).getChiefdomCode());
        assertEquals("D001", result.get(0).getDistrictCode());
        assertEquals(20L, result.get(1).getId());
        assertEquals("Another Sub Village", result.get(1).getName());
    }

    @Test
    void testGetSubVillagesByIds_EmptyList() {
        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByIds(new ArrayList<>());

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByIds_NullList() {
        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByIds(null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByIds_NullResult() {
        // Given
        List<Long> ids = Arrays.asList(testSubVillageId);
        when(subVillageRepository.getSubVillagesByIds(ids))
                .thenReturn(null);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByIds(ids);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetUnlinkedSubVillages_Success() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setDistrictId(1000L);
        request.setChiefdomId(10000L);
        request.setVillageId(testVillageId);
        request.setHealthFacilityId(500L);
        request.setSearchTerm("Test");

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getUnlinkedSubVillages(100L, 1000L, 10000L, testVillageId, 500L, "Test"))
                .thenReturn(subVillages);

        // When
        List<SubVillageDTO> result = subVillageService.getUnlinkedSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
    }

    @Test
    void testGetUnlinkedSubVillages_EmptyResult() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        when(subVillageRepository.getUnlinkedSubVillages(100L, null, null, null, null, null))
                .thenReturn(new ArrayList<>());

        // When
        List<SubVillageDTO> result = subVillageService.getUnlinkedSubVillages(request);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetUnlinkedSubVillages_NullResult() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        when(subVillageRepository.getUnlinkedSubVillages(null, null, null, null, null, null))
                .thenReturn(null);

        // When
        List<SubVillageDTO> result = subVillageService.getUnlinkedSubVillages(request);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillages_MultipleResults() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setVillageId(testVillageId);

        SubVillage subVillage2 = new SubVillage();
        subVillage2.setId(20L);
        subVillage2.setName("Second Sub Village");
        subVillage2.setCode("V002");
        subVillage2.setVillageId(testVillageId);
        subVillage2.setActive(true);
        subVillage2.setDeleted(false);

        List<SubVillage> subVillages = Arrays.asList(testSubVillage, subVillage2);
        when(subVillageRepository.getSubVillages(null, null, null, testVillageId, null))
                .thenReturn(subVillages);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals(20L, result.get(1).getId());
        assertEquals("Second Sub Village", result.get(1).getName());
    }
}

