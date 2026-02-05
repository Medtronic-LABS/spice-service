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
}

