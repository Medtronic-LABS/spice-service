package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.adminservice.model.dto.DataRequestDTO;
import com.mdtlabs.coreplatform.adminservice.repository.SsSubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.UserRepository;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;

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

    @Mock
    private SsSubVillageRepository ssSubVillageRepository;

    @Mock
    private UserRepository userRepository;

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

        lenient().when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(any()))
                .thenReturn(Collections.emptyMap());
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
        assertTrue(subVillageService.isValidSubVillageCode("V00"));       // shorter than generated format is valid
        assertTrue(subVillageService.isValidSubVillageCode("V0001"));     // longer than generated format is valid
        assertTrue(subVillageService.isValidSubVillageCode("555202101")); // numeric codes from Excel are valid
        assertTrue(subVillageService.isValidSubVillageCode("V-01"));      // hyphen allowed
        assertTrue(subVillageService.isValidSubVillageCode("V 01"));      // space allowed
        assertTrue(subVillageService.isValidSubVillageCode("AB-12 CD"));  // mixed hyphen and space allowed
    }

    @Test
    void testIsValidSubVillageCode_InvalidCode() {
        // When/Then
        assertFalse(subVillageService.isValidSubVillageCode(null));
        assertFalse(subVillageService.isValidSubVillageCode(""));
        assertFalse(subVillageService.isValidSubVillageCode("V@01"));  // @ not allowed
        assertFalse(subVillageService.isValidSubVillageCode("V#01"));  // # not allowed
        assertFalse(subVillageService.isValidSubVillageCode("V/01"));  // slash not allowed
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
        // Mock SS repository - no SS assigned
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(Collections.emptyMap());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals("Test Sub Village", result.get(0).getName());
        // Verify SS info is null (no SS assigned)
        assertNull(result.get(0).getAssignedShasthyaShebikaId());
        assertNull(result.get(0).getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testGetSubVillages_WithSSAssignment() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setVillageId(testVillageId);

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillages(null, null, null, testVillageId, null))
                .thenReturn(subVillages);

        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(100L);
        ss.setName("Rashida Begum");
        ss.setSsId("SS01");
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(testSubVillageId, ss);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(testSubVillageId, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(activeMap);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        // Verify SS info is populated
        assertEquals(100L, result.get(0).getAssignedShasthyaShebikaId());
        assertEquals("Rashida Begum", result.get(0).getAssignedShasthyaShebikaName());
        assertEquals("SS01", result.get(0).getAssignedShasthyaShebikaSsId());
        assertTrue(result.get(0).getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testGetSubVillages_UnassignedVillage_PopulatesPreviousAssignment() {
        // Given: a currently-unassigned sub-village that was previously assigned to a now-inactive SS
        DataRequestDTO request = new DataRequestDTO();
        request.setVillageId(testVillageId);

        when(subVillageRepository.getSubVillages(null, null, null, testVillageId, null))
                .thenReturn(Arrays.asList(testSubVillage));
        // No current active assignment
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(Collections.emptyMap());

        ShasthyaShebika previousSs = new ShasthyaShebika();
        previousSs.setId(200L);
        previousSs.setName("Former SS");
        previousSs.setSsId("SS07");
        previousSs.setActive(false);
        previousSs.setDeleted(false);
        previousSs.setShasthyaKormiId(77L);
        java.util.Date olderRow = new java.util.Date(1_600_000_000_000L);
        java.util.Date newerRow = new java.util.Date(1_700_000_000_000L);
        when(ssSubVillageRepository.findPreviousAssignmentsBySubVillageIdsRaw(Arrays.asList(testSubVillageId)))
                .thenReturn(List.of(
                        new Object[] { testSubVillageId, previousSs, olderRow },
                        new Object[] { testSubVillageId, previousSs, newerRow }));

        User previousKormi = new User();
        previousKormi.setId(77L);
        previousKormi.setFirstName("Former");
        previousKormi.setLastName("Kormi");
        previousKormi.setActive(true);
        previousKormi.setDeleted(false);
        when(userRepository.findAllById(java.util.Set.of(77L))).thenReturn(List.of(previousKormi));

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then: previous-assignment fields populated from the most recent historical row
        SubVillageDTO dto = result.get(0);
        assertNull(dto.getAssignedShasthyaShebikaId());
        assertEquals(200L, dto.getPreviousShasthyaShebikaId());
        assertEquals("SS07", dto.getPreviousShasthyaShebikaSsId());
        assertEquals("Former SS", dto.getPreviousShasthyaShebikaName());
        assertEquals(Boolean.FALSE, dto.getPreviousShasthyaShebikaIsActive());
        assertEquals(Boolean.FALSE, dto.getPreviousShasthyaShebikaIsDeleted());
        assertEquals(newerRow, dto.getPreviousAssignmentUnassignedAt());
        // Previous SK context populated (may differ from the current SK)
        assertEquals(77L, dto.getPreviousShasthyaKormiId());
        assertEquals("Former Kormi", dto.getPreviousShasthyaKormiName());
        assertEquals(Boolean.TRUE, dto.getPreviousShasthyaKormiIsActive());
        assertEquals(Boolean.FALSE, dto.getPreviousShasthyaKormiIsDeleted());
    }

    @Test
    void testGetSubVillages_AssignedVillage_DoesNotPopulatePreviousAssignment() {
        // Given: a currently-assigned village should never get previous-assignment fields
        DataRequestDTO request = new DataRequestDTO();
        request.setVillageId(testVillageId);
        when(subVillageRepository.getSubVillages(null, null, null, testVillageId, null))
                .thenReturn(Arrays.asList(testSubVillage));

        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(100L);
        ss.setName("Active SS");
        ss.setSsId("SS01");
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(testSubVillageId, ss);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(ssMap);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNull(result.get(0).getPreviousShasthyaShebikaId());
        // Previous-assignment query is skipped entirely when nothing is unassigned
        verify(ssSubVillageRepository, never()).findPreviousAssignmentsBySubVillageIdsRaw(any());
    }

    @Test
    void testGetSubVillages_PopulatesSkInfoAndStatuses() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setVillageId(testVillageId);

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillages(null, null, null, testVillageId, null))
                .thenReturn(subVillages);

        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(100L);
        ss.setName("Rashida Begum");
        ss.setSsId("SS01");
        ss.setShasthyaKormiId(42L);
        ss.setActive(true);
        ss.setDeleted(false);
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(testSubVillageId, ss);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(ssMap);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(Map.of(testSubVillageId, true));

        User kormiUser = new User();
        kormiUser.setId(42L);
        kormiUser.setFirstName("Jahanara");
        kormiUser.setLastName("Begum");
        kormiUser.setActive(false);
        kormiUser.setDeleted(true);
        when(userRepository.findAllById(List.of(42L))).thenReturn(List.of(kormiUser));

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        SubVillageDTO dto = result.get(0);
        assertEquals(Boolean.TRUE, dto.getAssignedShasthyaShebikaIsActive());
        assertEquals(Boolean.FALSE, dto.getAssignedShasthyaShebikaIsDeleted());
        assertEquals(42L, dto.getAssignedShasthyaKormiId());
        assertEquals("Jahanara Begum", dto.getAssignedShasthyaKormiName());
        assertEquals(Boolean.FALSE, dto.getAssignedShasthyaKormiIsActive());
        assertEquals(Boolean.TRUE, dto.getAssignedShasthyaKormiIsDeleted());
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
        // SS repository should not be called for empty results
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
        // Mock SS repository - no SS assigned
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(Collections.emptyMap());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByVillageId(testVillageId, searchTerm);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals(testVillageId, result.get(0).getVillageId());
        // Verify SS info is null (no SS assigned)
        assertNull(result.get(0).getAssignedShasthyaShebikaId());
        assertNull(result.get(0).getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testGetSubVillagesByVillageId_WithSSAssignment() {
        // Given
        String searchTerm = "Test";
        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageId(testVillageId, searchTerm))
                .thenReturn(subVillages);

        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(100L);
        ss.setName("Rashida Begum");
        ss.setSsId("SS01");
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(testSubVillageId, ss);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(testSubVillageId, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(testSubVillageId)))
                .thenReturn(activeMap);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByVillageId(testVillageId, searchTerm);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        // Verify SS info is populated
        assertEquals(100L, result.get(0).getAssignedShasthyaShebikaId());
        assertEquals("Rashida Begum", result.get(0).getAssignedShasthyaShebikaName());
        assertEquals("SS01", result.get(0).getAssignedShasthyaShebikaSsId());
        assertTrue(result.get(0).getAssignedShasthyaShebikaIsActive());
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
        // Mock SS repository - no SS assigned
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(ids))
                .thenReturn(Collections.emptyMap());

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
        // Verify SS info is null (no SS assigned)
        assertNull(result.get(0).getAssignedShasthyaShebikaId());
        assertNull(result.get(1).getAssignedShasthyaShebikaId());
        assertNull(result.get(0).getAssignedShasthyaShebikaIsActive());
        assertNull(result.get(1).getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testGetSubVillagesByIds_WithSSAssignment() {
        // Given
        List<Long> ids = Arrays.asList(testSubVillageId, 20L);
        Object[] result1 = new Object[]{testSubVillageId, "Test Sub Village", "V001", "Rural", 
                testVillageId, 100L, 1000L, 10000L, "C001", "D001"};
        Object[] result2 = new Object[]{20L, "Another Sub Village", "V002", "Urban", 
                testVillageId, 100L, 1000L, 10000L, "C001", "D001"};
        List<Object[]> results = Arrays.asList(result1, result2);
        when(subVillageRepository.getSubVillagesByIds(ids))
                .thenReturn(results);

        ShasthyaShebika ss1 = new ShasthyaShebika();
        ss1.setId(100L);
        ss1.setName("Rashida Begum");
        ss1.setSsId("SS01");

        ShasthyaShebika ss2 = new ShasthyaShebika();
        ss2.setId(101L);
        ss2.setName("Fatima Khatun");
        ss2.setSsId("SS02");

        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(testSubVillageId, ss1);
        ssMap.put(20L, ss2);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(ids))
                .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(testSubVillageId, true);
        activeMap.put(20L, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(ids))
                .thenReturn(activeMap);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillagesByIds(ids);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        // Verify SS info is populated for both
        assertEquals(100L, result.get(0).getAssignedShasthyaShebikaId());
        assertEquals("Rashida Begum", result.get(0).getAssignedShasthyaShebikaName());
        assertEquals("SS01", result.get(0).getAssignedShasthyaShebikaSsId());
        assertTrue(result.get(0).getAssignedShasthyaShebikaIsActive());
        assertEquals(101L, result.get(1).getAssignedShasthyaShebikaId());
        assertEquals("Fatima Khatun", result.get(1).getAssignedShasthyaShebikaName());
        assertEquals("SS02", result.get(1).getAssignedShasthyaShebikaSsId());
        assertTrue(result.get(1).getAssignedShasthyaShebikaIsActive());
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
    void testGetSubVillageBasicsByIds_DoesNotPopulateAssignmentInfo() {
        List<Long> ids = Arrays.asList(testSubVillageId);
        Object[] row = new Object[] {
                testSubVillageId, "Village A", "V001", "type", 10L, 1L, 2L, 3L, "C01", "D01"
        };
        when(subVillageRepository.getSubVillagesByIds(ids)).thenReturn(Collections.singletonList(row));

        List<SubVillageDTO> result = subVillageService.getSubVillageBasicsByIds(ids);

        assertEquals(1, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertNull(result.get(0).getAssignedShasthyaShebikaId());
        assertNull(result.get(0).getPreviousShasthyaShebikaId());
        verify(ssSubVillageRepository, never()).findShasthyaShebikaBySubVillageIds(any());
        verify(ssSubVillageRepository, never()).findPreviousAssignmentsBySubVillageIdsRaw(any());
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
        // IMPORTANT: Unlinked sub-villages should NOT have SS info populated
        // Verify SS repository is NOT called for unlinked sub-villages
        assertNull(result.get(0).getAssignedShasthyaShebikaId());
        assertNull(result.get(0).getAssignedShasthyaShebikaName());
        assertNull(result.get(0).getAssignedShasthyaShebikaSsId());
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
        // Mock SS repository - no SS assigned
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(testSubVillageId, 20L)))
                .thenReturn(Collections.emptyMap());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(testSubVillageId, result.get(0).getId());
        assertEquals(20L, result.get(1).getId());
        assertEquals("Second Sub Village", result.get(1).getName());
        // Verify SS info is null (no SS assigned)
        assertNull(result.get(0).getAssignedShasthyaShebikaId());
        assertNull(result.get(1).getAssignedShasthyaShebikaId());
    }

    @Test
    void testGetSubVillagesByVillageIds_WithSSAssignment() {
        // Given
        List<Long> villageIds = Arrays.asList(1L, 2L);
        
        SubVillage subVillage1 = new SubVillage();
        subVillage1.setId(10L);
        subVillage1.setName("Sub Village 1");
        subVillage1.setVillageId(1L);
        subVillage1.setActive(true);
        subVillage1.setDeleted(false);

        SubVillage subVillage2 = new SubVillage();
        subVillage2.setId(20L);
        subVillage2.setName("Sub Village 2");
        subVillage2.setVillageId(1L);
        subVillage2.setActive(true);
        subVillage2.setDeleted(false);

        SubVillage subVillage3 = new SubVillage();
        subVillage3.setId(30L);
        subVillage3.setName("Sub Village 3");
        subVillage3.setVillageId(2L);
        subVillage3.setActive(true);
        subVillage3.setDeleted(false);

        List<SubVillage> allSubVillages = Arrays.asList(subVillage1, subVillage2, subVillage3);
        when(subVillageRepository.getSubVillagesByVillageIds(villageIds))
                .thenReturn(allSubVillages);

        ShasthyaShebika ss1 = new ShasthyaShebika();
        ss1.setId(100L);
        ss1.setName("Rashida Begum");
        ss1.setSsId("SS01");

        ShasthyaShebika ss2 = new ShasthyaShebika();
        ss2.setId(101L);
        ss2.setName("Fatima Khatun");
        ss2.setSsId("SS02");

        // Sub-village 10 and 30 have SS assigned, 20 does not
        // Note: populateShasthyaShebikaInfo is called separately for each list in the map via forEach
        // The order of processing is not guaranteed, so we stub for both possible calls
        
        // Combined map for all SS assignments
        Map<Long, ShasthyaShebika> allSsMap = new HashMap<>();
        allSsMap.put(10L, ss1);
        allSsMap.put(30L, ss2);
        
        // Stub for village 1 sub-villages [10, 20] - only 10 has SS
        Map<Long, ShasthyaShebika> ssMap1 = new HashMap<>();
        ssMap1.put(10L, ss1);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(10L, 20L)))
                .thenReturn(ssMap1);
        Map<Long, Boolean> activeMap1 = new HashMap<>();
        activeMap1.put(10L, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(10L, 20L)))
                .thenReturn(activeMap1);
        
        // Stub for village 2 sub-villages [30] - 30 has SS
        Map<Long, ShasthyaShebika> ssMap2 = new HashMap<>();
        ssMap2.put(30L, ss2);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(30L)))
                .thenReturn(ssMap2);
        Map<Long, Boolean> activeMap2 = new HashMap<>();
        activeMap2.put(30L, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(30L)))
                .thenReturn(activeMap2);

        // When
        Map<Long, List<SubVillageDTO>> result = subVillageService.getSubVillagesByVillageIds(villageIds);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.containsKey(1L));
        assertTrue(result.containsKey(2L));
        
        List<SubVillageDTO> village1SubVillages = result.get(1L);
        assertEquals(2, village1SubVillages.size());
        // Verify SS info for sub-village 10
        SubVillageDTO sv10 = village1SubVillages.stream()
            .filter(sv -> sv.getId().equals(10L))
            .findFirst()
            .orElse(null);
        assertNotNull(sv10);
        assertEquals(100L, sv10.getAssignedShasthyaShebikaId());
        assertEquals("Rashida Begum", sv10.getAssignedShasthyaShebikaName());
        assertEquals("SS01", sv10.getAssignedShasthyaShebikaSsId());
        assertTrue(sv10.getAssignedShasthyaShebikaIsActive());
        
        // Verify SS info is null for sub-village 20
        SubVillageDTO sv20 = village1SubVillages.stream()
            .filter(sv -> sv.getId().equals(20L))
            .findFirst()
            .orElse(null);
        assertNotNull(sv20);
        assertNull(sv20.getAssignedShasthyaShebikaId());
        assertNull(sv20.getAssignedShasthyaShebikaIsActive());
        
        List<SubVillageDTO> village2SubVillages = result.get(2L);
        assertEquals(1, village2SubVillages.size());
        // Verify SS info for sub-village 30
        assertEquals(101L, village2SubVillages.get(0).getAssignedShasthyaShebikaId());
        assertEquals("Fatima Khatun", village2SubVillages.get(0).getAssignedShasthyaShebikaName());
        assertEquals("SS02", village2SubVillages.get(0).getAssignedShasthyaShebikaSsId());
        assertTrue(village2SubVillages.get(0).getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testGetSubVillagesByVillageIds_NullVillageIds_ReturnsEmptyMap() {
        Map<Long, List<SubVillageDTO>> result = subVillageService.getSubVillagesByVillageIds(null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByVillageIds_EmptyVillageIds_ReturnsEmptyMap() {
        Map<Long, List<SubVillageDTO>> result = subVillageService.getSubVillagesByVillageIds(Collections.emptyList());

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillages_VillageIdsExceedsMax_TruncatesToMax() {
        // MAX_VILLAGE_IDS = 1000: create 1001 ids, sanitize should truncate to 1000
        List<Long> largeList = new ArrayList<>();
        for (long i = 1; i <= 1001; i++) {
            largeList.add(i);
        }
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setVillageIds(largeList);

        when(subVillageRepository.getSubVillagesByVillageIdsFilter(
                eq(100L), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(subVillageRepository).getSubVillagesByVillageIdsFilter(
                eq(100L), any(), any(), org.mockito.ArgumentMatchers.argThat((List<Long> list) -> list != null && list.size() == 1000), any());
    }

    @Test
    void testGetSubVillagesByVillageIds_NoSSAssignment() {
        // Given
        List<Long> villageIds = Arrays.asList(1L);
        
        SubVillage subVillage1 = new SubVillage();
        subVillage1.setId(10L);
        subVillage1.setName("Sub Village 1");
        subVillage1.setVillageId(1L);
        subVillage1.setActive(true);
        subVillage1.setDeleted(false);

        List<SubVillage> allSubVillages = Arrays.asList(subVillage1);
        when(subVillageRepository.getSubVillagesByVillageIds(villageIds))
                .thenReturn(allSubVillages);
        // Mock SS repository - no SS assigned
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(10L)))
                .thenReturn(Collections.emptyMap());

        // When
        Map<Long, List<SubVillageDTO>> result = subVillageService.getSubVillagesByVillageIds(villageIds);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        List<SubVillageDTO> subVillages = result.get(1L);
        assertEquals(1, subVillages.size());
        // Verify SS info is null (no SS assigned)
        assertNull(subVillages.get(0).getAssignedShasthyaShebikaId());
        assertNull(subVillages.get(0).getAssignedShasthyaShebikaIsActive());
    }

    // Tests for populateShasthyaShebikaInfo helper method (Step 3)
    
    /**
     * Helper method to invoke the private populateShasthyaShebikaInfo method using reflection.
     */
    private void invokePopulateShasthyaShebikaInfo(List<SubVillageDTO> subVillages) throws Exception {
        Method method = SubVillageServiceImpl.class.getDeclaredMethod(
            "populateShasthyaShebikaInfo", List.class);
        method.setAccessible(true);
        method.invoke(subVillageService, subVillages);
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithSSAssignments() throws Exception {
        // Given
        SubVillageDTO subVillage1 = new SubVillageDTO(10L, "Sub Village 1", 1L);
        SubVillageDTO subVillage2 = new SubVillageDTO(20L, "Sub Village 2", 1L);
        SubVillageDTO subVillage3 = new SubVillageDTO(30L, "Sub Village 3", 1L);
        List<SubVillageDTO> subVillages = Arrays.asList(subVillage1, subVillage2, subVillage3);

        ShasthyaShebika ss1 = new ShasthyaShebika();
        ss1.setId(100L);
        ss1.setName("Rashida Begum");
        ss1.setSsId("SS01");
        ss1.setActive(true);
        ss1.setDeleted(false);

        ShasthyaShebika ss2 = new ShasthyaShebika();
        ss2.setId(101L);
        ss2.setName("Fatima Khatun");
        ss2.setSsId("SS02");
        ss2.setActive(true);
        ss2.setDeleted(false);

        // Sub-village 10 and 20 have SS assigned, 30 does not
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(10L, ss1);
        ssMap.put(20L, ss2);

        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(10L, 20L, 30L)))
            .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(10L, true);
        activeMap.put(20L, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(10L, 20L, 30L)))
            .thenReturn(activeMap);

        // When
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then
        // Sub-village 1 should have SS info
        assertEquals(100L, subVillage1.getAssignedShasthyaShebikaId());
        assertEquals("Rashida Begum", subVillage1.getAssignedShasthyaShebikaName());
        assertEquals("SS01", subVillage1.getAssignedShasthyaShebikaSsId());
        assertTrue(subVillage1.getAssignedShasthyaShebikaIsActive());

        // Sub-village 2 should have SS info
        assertEquals(101L, subVillage2.getAssignedShasthyaShebikaId());
        assertEquals("Fatima Khatun", subVillage2.getAssignedShasthyaShebikaName());
        assertEquals("SS02", subVillage2.getAssignedShasthyaShebikaSsId());
        assertTrue(subVillage2.getAssignedShasthyaShebikaIsActive());

        // Sub-village 3 should NOT have SS info (no assignment)
        assertNull(subVillage3.getAssignedShasthyaShebikaId());
        assertNull(subVillage3.getAssignedShasthyaShebikaName());
        assertNull(subVillage3.getAssignedShasthyaShebikaSsId());
        assertNull(subVillage3.getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithNoSSAssignments() throws Exception {
        // Given
        SubVillageDTO subVillage1 = new SubVillageDTO(10L, "Sub Village 1", 1L);
        SubVillageDTO subVillage2 = new SubVillageDTO(20L, "Sub Village 2", 1L);
        List<SubVillageDTO> subVillages = Arrays.asList(subVillage1, subVillage2);

        // No SS assignments
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(10L, 20L)))
            .thenReturn(Collections.emptyMap());

        // When
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then - All SS fields should be null
        assertNull(subVillage1.getAssignedShasthyaShebikaId());
        assertNull(subVillage1.getAssignedShasthyaShebikaName());
        assertNull(subVillage1.getAssignedShasthyaShebikaSsId());
        assertNull(subVillage1.getAssignedShasthyaShebikaIsActive());

        assertNull(subVillage2.getAssignedShasthyaShebikaId());
        assertNull(subVillage2.getAssignedShasthyaShebikaName());
        assertNull(subVillage2.getAssignedShasthyaShebikaSsId());
        assertNull(subVillage2.getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithInactiveOnlyAssignment() throws Exception {
        // Given
        SubVillageDTO subVillage = new SubVillageDTO(10L, "Sub Village 1", 1L);
        List<SubVillageDTO> subVillages = Arrays.asList(subVillage);

        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(10L)))
            .thenReturn(Collections.emptyMap());
        Map<Long, Boolean> inactiveOnlyMap = new HashMap<>();
        inactiveOnlyMap.put(10L, false);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(10L)))
            .thenReturn(inactiveOnlyMap);

        // When
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then
        assertNull(subVillage.getAssignedShasthyaShebikaId());
        assertNull(subVillage.getAssignedShasthyaShebikaName());
        assertNull(subVillage.getAssignedShasthyaShebikaSsId());
        assertFalse(subVillage.getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithNullList() throws Exception {
        // Given
        List<SubVillageDTO> subVillages = null;

        // When - Should not throw exception
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then - method returns early for null input
        assertNull(subVillages);
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithEmptyList() throws Exception {
        // Given
        List<SubVillageDTO> subVillages = new ArrayList<>();

        // When - Should not throw exception
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then - method returns early for empty input
        assertTrue(subVillages.isEmpty());
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithNullSubVillageIds() throws Exception {
        // Given
        SubVillageDTO subVillage1 = new SubVillageDTO(null, "Sub Village 1", 1L); // null ID
        SubVillageDTO subVillage2 = new SubVillageDTO(20L, "Sub Village 2", 1L);
        List<SubVillageDTO> subVillages = Arrays.asList(subVillage1, subVillage2);

        ShasthyaShebika ss2 = new ShasthyaShebika();
        ss2.setId(101L);
        ss2.setName("Fatima Khatun");
        ss2.setSsId("SS02");

        // Only sub-village 20 should be queried (null IDs are filtered out)
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(20L, ss2);

        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(20L)))
            .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(20L, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(20L)))
            .thenReturn(activeMap);

        // When
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then
        // Sub-village 1 with null ID should not have SS info
        assertNull(subVillage1.getAssignedShasthyaShebikaId());
        assertNull(subVillage1.getAssignedShasthyaShebikaName());
        assertNull(subVillage1.getAssignedShasthyaShebikaSsId());
        assertNull(subVillage1.getAssignedShasthyaShebikaIsActive());

        // Sub-village 2 should have SS info
        assertEquals(101L, subVillage2.getAssignedShasthyaShebikaId());
        assertEquals("Fatima Khatun", subVillage2.getAssignedShasthyaShebikaName());
        assertEquals("SS02", subVillage2.getAssignedShasthyaShebikaSsId());
        assertTrue(subVillage2.getAssignedShasthyaShebikaIsActive());
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithAllNullIds() throws Exception {
        // Given
        SubVillageDTO subVillage1 = new SubVillageDTO(null, "Sub Village 1", 1L);
        SubVillageDTO subVillage2 = new SubVillageDTO(null, "Sub Village 2", 1L);
        List<SubVillageDTO> subVillages = Arrays.asList(subVillage1, subVillage2);

        // When - Should not call repository as all IDs are null
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then - No SS info should be populated
        assertNull(subVillage1.getAssignedShasthyaShebikaId());
        assertNull(subVillage2.getAssignedShasthyaShebikaId());
    }

    @Test
    void testPopulateShasthyaShebikaInfo_WithSingleSubVillage() throws Exception {
        // Given
        SubVillageDTO subVillage = new SubVillageDTO(10L, "Sub Village 1", 1L);
        List<SubVillageDTO> subVillages = Arrays.asList(subVillage);

        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(100L);
        ss.setName("Rashida Begum");
        ss.setSsId("SS01");

        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(10L, ss);

        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Arrays.asList(10L)))
            .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(10L, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(Arrays.asList(10L)))
            .thenReturn(activeMap);

        // When
        invokePopulateShasthyaShebikaInfo(subVillages);

        // Then
        assertEquals(100L, subVillage.getAssignedShasthyaShebikaId());
        assertEquals("Rashida Begum", subVillage.getAssignedShasthyaShebikaName());
        assertEquals("SS01", subVillage.getAssignedShasthyaShebikaSsId());
        assertTrue(subVillage.getAssignedShasthyaShebikaIsActive());
    }

    // ========== Issue 3: Tests for villageIds validation/sanitization ==========

    @Test
    void testGetSubVillages_WithMultipleVillageIds() {
        // Given
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setDistrictId(1000L);
        request.setChiefdomId(10000L);
        request.setVillageIds(Arrays.asList(1L, 2L, 3L));

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageIdsFilter(
                eq(100L), eq(1000L), eq(10000L), any(), any()))
                .thenReturn(subVillages);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(any()))
                .thenReturn(Collections.emptyMap());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        verify(subVillageRepository).getSubVillagesByVillageIdsFilter(
                eq(100L), eq(1000L), eq(10000L), any(), any());
    }

    @Test
    void testGetSubVillages_VillageIdsWithNullValues() {
        // Given - villageIds list contains null values that should be filtered out
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        List<Long> villageIdsWithNulls = new ArrayList<>();
        villageIdsWithNulls.add(1L);
        villageIdsWithNulls.add(null);
        villageIdsWithNulls.add(2L);
        villageIdsWithNulls.add(null);
        request.setVillageIds(villageIdsWithNulls);

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageIdsFilter(
                eq(100L), any(), any(), any(), any()))
                .thenReturn(subVillages);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(any()))
                .thenReturn(Collections.emptyMap());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then - should succeed with nulls filtered out
        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void testGetSubVillages_VillageIdsWithNegativeValues() {
        // Given - villageIds list contains negative values that should be filtered out
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setVillageIds(Arrays.asList(-1L, -5L, 0L));

        // When - all IDs invalid, should fall back to non-filtered query
        when(subVillageRepository.getSubVillages(100L, null, null, null, null))
                .thenReturn(new ArrayList<>());

        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then - should fall through to getSubVillages (not getSubVillagesByVillageIdsFilter)
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(subVillageRepository).getSubVillages(100L, null, null, null, null);
        verify(subVillageRepository, never()).getSubVillagesByVillageIdsFilter(any(), any(), any(), any(), any());
    }

    @Test
    void testGetSubVillages_VillageIdsAllNulls() {
        // Given - villageIds list contains only null values
        DataRequestDTO request = new DataRequestDTO();
        List<Long> allNulls = new ArrayList<>();
        allNulls.add(null);
        allNulls.add(null);
        request.setVillageIds(allNulls);

        when(subVillageRepository.getSubVillages(null, null, null, null, null))
                .thenReturn(new ArrayList<>());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then - sanitized to null, falls through to getSubVillages
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(subVillageRepository).getSubVillages(null, null, null, null, null);
    }

    @Test
    void testGetSubVillages_VillageIdsWithDuplicates() {
        // Given - villageIds list contains duplicate values that should be deduplicated
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setVillageIds(Arrays.asList(1L, 1L, 2L, 2L, 3L));

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageIdsFilter(
                eq(100L), any(), any(), any(), any()))
                .thenReturn(subVillages);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(any()))
                .thenReturn(Collections.emptyMap());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void testGetSubVillages_EmptyVillageIdsList() {
        // Given - explicit empty list should fall through to getSubVillages
        DataRequestDTO request = new DataRequestDTO();
        request.setVillageIds(new ArrayList<>());

        when(subVillageRepository.getSubVillages(null, null, null, null, null))
                .thenReturn(new ArrayList<>());

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(subVillageRepository).getSubVillages(null, null, null, null, null);
    }

    @Test
    void testGetSubVillages_VillageIdsFilterWithSsPopulation() {
        // Given - filtering by village IDs with SS info populated
        DataRequestDTO request = new DataRequestDTO();
        request.setCountryId(100L);
        request.setVillageIds(Arrays.asList(1L, 2L));

        List<SubVillage> subVillages = Arrays.asList(testSubVillage);
        when(subVillageRepository.getSubVillagesByVillageIdsFilter(
                eq(100L), any(), any(), any(), any()))
                .thenReturn(subVillages);

        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(500L);
        ss.setName("Test SS");
        ss.setSsId("SS500");
        Map<Long, ShasthyaShebika> ssMap = new HashMap<>();
        ssMap.put(testSubVillageId, ss);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(any()))
                .thenReturn(ssMap);
        Map<Long, Boolean> activeMap = new HashMap<>();
        activeMap.put(testSubVillageId, true);
        when(ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(any()))
                .thenReturn(activeMap);

        // When
        List<SubVillageDTO> result = subVillageService.getSubVillages(request);

        // Then - SS info should be populated even when using villageIds filter
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(500L, result.get(0).getAssignedShasthyaShebikaId());
        assertTrue(result.get(0).getAssignedShasthyaShebikaIsActive());
    }
}

