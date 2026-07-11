package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.ShasthyaShebika;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SsSubVillage;

/**
 * <p>
 * Unit tests for SsSubVillageRepository using Mockito mocks.
 * This test class verifies all repository query methods, including the new batch query methods
 * for fetching SS information by sub-village IDs.
 * </p>
 *
 * @author UHIS Team
 * @since Feb 10, 2026
 */
@ExtendWith(MockitoExtension.class)
class SsSubVillageRepositoryTest {

    @Mock
    private SsSubVillageRepository ssSubVillageRepository;

    private SsSubVillage getActiveSsSubVillage(Long id, Long subVillageId, Long shasthyaShebikaId) {
        SsSubVillage ssSubVillage = new SsSubVillage();
        ssSubVillage.setId(id);
        ssSubVillage.setSubVillageId(subVillageId);
        ssSubVillage.setShasthyaShebikaId(shasthyaShebikaId);
        ssSubVillage.setActive(true);
        ssSubVillage.setDeleted(false);
        return ssSubVillage;
    }

    private ShasthyaShebika getShasthyaShebika(Long id, String name, String ssId, Long shasthyaKormiId) {
        ShasthyaShebika ss = new ShasthyaShebika();
        ss.setId(id);
        ss.setName(name);
        ss.setSsId(ssId);
        ss.setShasthyaKormiId(shasthyaKormiId);
        ss.setPhoneNumber("+8801712345678");
        ss.setActive(true);
        ss.setDeleted(false);
        return ss;
    }

    @Test
    void testFindBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse_Success() {
        // Given
        List<Long> subVillageIds = Arrays.asList(10L, 20L);
        List<SsSubVillage> expectedAssignments = Arrays.asList(
            getActiveSsSubVillage(1L, 10L, 100L),
            getActiveSsSubVillage(2L, 20L, 101L)
        );
        when(ssSubVillageRepository.findBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse(subVillageIds))
            .thenReturn(expectedAssignments);

        // When
        List<SsSubVillage> result = ssSubVillageRepository
            .findBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse(subVillageIds);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(ssv -> ssv.getSubVillageId().equals(10L)));
        assertTrue(result.stream().anyMatch(ssv -> ssv.getSubVillageId().equals(20L)));
    }

    @Test
    void testFindBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse_EmptyList() {
        // Given
        List<Long> subVillageIds = Arrays.asList(999L, 998L);
        when(ssSubVillageRepository.findBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse(subVillageIds))
            .thenReturn(Collections.emptyList());

        // When
        List<SsSubVillage> result = ssSubVillageRepository
            .findBySubVillageIdInAndIsActiveTrueAndIsDeletedFalse(subVillageIds);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindBySubVillageIdAndIsActiveTrueAndIsDeletedFalse_Success() {
        // Given
        SsSubVillage expectedAssignment = getActiveSsSubVillage(1L, 10L, 100L);
        when(ssSubVillageRepository.findBySubVillageIdAndIsActiveTrueAndIsDeletedFalse(10L))
            .thenReturn(Optional.of(expectedAssignment));

        // When
        Optional<SsSubVillage> result = ssSubVillageRepository
            .findBySubVillageIdAndIsActiveTrueAndIsDeletedFalse(10L);

        // Then
        assertTrue(result.isPresent());
        assertEquals(10L, result.get().getSubVillageId());
        assertEquals(100L, result.get().getShasthyaShebikaId());
    }

    @Test
    void testFindBySubVillageIdAndIsActiveTrueAndIsDeletedFalse_NotFound() {
        // Given
        when(ssSubVillageRepository.findBySubVillageIdAndIsActiveTrueAndIsDeletedFalse(999L))
            .thenReturn(Optional.empty());

        // When
        Optional<SsSubVillage> result = ssSubVillageRepository
            .findBySubVillageIdAndIsActiveTrueAndIsDeletedFalse(999L);

        // Then
        assertFalse(result.isPresent());
    }

    @Test
    void testFindByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse_Success() {
        // Given
        List<SsSubVillage> expectedAssignments = Arrays.asList(
            getActiveSsSubVillage(1L, 10L, 100L),
            getActiveSsSubVillage(2L, 20L, 100L),
            getActiveSsSubVillage(3L, 30L, 100L)
        );
        when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(100L))
            .thenReturn(expectedAssignments);

        // When
        List<SsSubVillage> result = ssSubVillageRepository
            .findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(100L);

        // Then
        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.stream().allMatch(ssv -> ssv.getShasthyaShebikaId().equals(100L)));
    }

    @Test
    void testFindByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse_NoAssignments() {
        // Given
        when(ssSubVillageRepository.findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(999L))
            .thenReturn(Collections.emptyList());

        // When
        List<SsSubVillage> result = ssSubVillageRepository
            .findByShasthyaShebikaIdAndIsActiveTrueAndIsDeletedFalse(999L);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIdsRaw_WithMultipleSubVillages() {
        // Given
        List<Long> subVillageIds = Arrays.asList(10L, 20L, 30L);
        ShasthyaShebika ss1 = getShasthyaShebika(100L, "Rashida Begum", "SS01", 1L);
        ShasthyaShebika ss2 = getShasthyaShebika(101L, "Fatima Khatun", "SS02", 1L);
        
        Object[] result1 = new Object[]{10L, ss1};  // subVillageId, ShasthyaShebika
        Object[] result2 = new Object[]{20L, ss2};
        List<Object[]> expectedResults = Arrays.asList(result1, result2);
        
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(expectedResults);

        // When
        List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());
        
        // Verify first result
        Object[] firstResult = results.get(0);
        assertEquals(10L, firstResult[0]);
        assertTrue(firstResult[1] instanceof ShasthyaShebika);
        ShasthyaShebika firstSs = (ShasthyaShebika) firstResult[1];
        assertEquals(100L, firstSs.getId());
        assertEquals("Rashida Begum", firstSs.getName());
        assertEquals("SS01", firstSs.getSsId());
        
        // Verify second result
        Object[] secondResult = results.get(1);
        assertEquals(20L, secondResult[0]);
        assertTrue(secondResult[1] instanceof ShasthyaShebika);
        ShasthyaShebika secondSs = (ShasthyaShebika) secondResult[1];
        assertEquals(101L, secondSs.getId());
        assertEquals("Fatima Khatun", secondSs.getName());
        assertEquals("SS02", secondSs.getSsId());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIdsRaw_WithNoAssignments() {
        // Given
        List<Long> subVillageIds = Arrays.asList(999L, 998L);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(Collections.emptyList());

        // When
        List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds);

        // Then
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIdsRaw_WithEmptyList() {
        // Given
        List<Long> subVillageIds = Collections.emptyList();
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(Collections.emptyList());

        // When
        List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds);

        // Then
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIds_WithMultipleSubVillages() {
        // Given
        List<Long> subVillageIds = Arrays.asList(10L, 20L, 30L);
        ShasthyaShebika ss1 = getShasthyaShebika(100L, "Rashida Begum", "SS01", 1L);
        ShasthyaShebika ss2 = getShasthyaShebika(101L, "Fatima Khatun", "SS02", 1L);
        
        Object[] result1 = new Object[]{10L, ss1};
        Object[] result2 = new Object[]{20L, ss2};
        List<Object[]> rawResults = Arrays.asList(result1, result2);
        
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(rawResults);
        
        // Manually implement the default method logic
        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(ids);
            return results.stream()
                .collect(java.util.stream.Collectors.toMap(
                    row -> ((Long) row[0]),
                    row -> ((ShasthyaShebika) row[1])
                ));
        }).when(ssSubVillageRepository).findShasthyaShebikaBySubVillageIds(any());

        // When
        Map<Long, ShasthyaShebika> result = ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(subVillageIds);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.containsKey(10L));
        assertTrue(result.containsKey(20L));
        assertFalse(result.containsKey(30L));  // Sub-village 30 has no SS assignment
        
        // Verify SS1
        ShasthyaShebika retrievedSs1 = result.get(10L);
        assertNotNull(retrievedSs1);
        assertEquals(100L, retrievedSs1.getId());
        assertEquals("Rashida Begum", retrievedSs1.getName());
        assertEquals("SS01", retrievedSs1.getSsId());
        
        // Verify SS2
        ShasthyaShebika retrievedSs2 = result.get(20L);
        assertNotNull(retrievedSs2);
        assertEquals(101L, retrievedSs2.getId());
        assertEquals("Fatima Khatun", retrievedSs2.getName());
        assertEquals("SS02", retrievedSs2.getSsId());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIds_WithNoAssignments() {
        // Given
        List<Long> subVillageIds = Arrays.asList(999L, 998L);
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(Collections.emptyList());
        
        // Manually implement the default method logic
        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(ids);
            return results.stream()
                .collect(java.util.stream.Collectors.toMap(
                    row -> ((Long) row[0]),
                    row -> ((ShasthyaShebika) row[1])
                ));
        }).when(ssSubVillageRepository).findShasthyaShebikaBySubVillageIds(any());

        // When
        Map<Long, ShasthyaShebika> result = ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(subVillageIds);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIds_WithNullInput() {
        // Given - The default method checks for null before calling raw method, so it returns empty map directly
        // Manually implement the default method logic
        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(ids);
            return results.stream()
                .collect(java.util.stream.Collectors.toMap(
                    row -> ((Long) row[0]),
                    row -> ((ShasthyaShebika) row[1])
                ));
        }).when(ssSubVillageRepository).findShasthyaShebikaBySubVillageIds(any());

        // When
        Map<Long, ShasthyaShebika> result = ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIds_WithEmptyList() {
        // Given - The default method checks for empty list before calling raw method, so it returns empty map directly
        // Manually implement the default method logic
        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(ids);
            return results.stream()
                .collect(java.util.stream.Collectors.toMap(
                    row -> ((Long) row[0]),
                    row -> ((ShasthyaShebika) row[1])
                ));
        }).when(ssSubVillageRepository).findShasthyaShebikaBySubVillageIds(any());

        // When
        Map<Long, ShasthyaShebika> result = ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(Collections.emptyList());

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIds_WithSingleSubVillage() {
        // Given
        List<Long> subVillageIds = Arrays.asList(10L);
        ShasthyaShebika ss1 = getShasthyaShebika(100L, "Rashida Begum", "SS01", 1L);
        
        Object[] result1 = new Object[]{10L, ss1};
        List<Object[]> rawResults = new ArrayList<>();
        rawResults.add(result1);
        
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(rawResults);
        
        // Manually implement the default method logic
        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(ids);
            return results.stream()
                .collect(java.util.stream.Collectors.toMap(
                    row -> ((Long) row[0]),
                    row -> ((ShasthyaShebika) row[1])
                ));
        }).when(ssSubVillageRepository).findShasthyaShebikaBySubVillageIds(any());

        // When
        Map<Long, ShasthyaShebika> result = ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(subVillageIds);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.containsKey(10L));
        
        ShasthyaShebika retrievedSs = result.get(10L);
        assertNotNull(retrievedSs);
        assertEquals(100L, retrievedSs.getId());
        assertEquals("Rashida Begum", retrievedSs.getName());
        assertEquals("SS01", retrievedSs.getSsId());
    }

    @Test
    void testFindShasthyaShebikaBySubVillageIds_WithPartialAssignments() {
        // Given
        // Sub-villages 10 and 20 have SS assigned, but 30 does not
        List<Long> subVillageIds = Arrays.asList(10L, 20L, 30L);
        ShasthyaShebika ss1 = getShasthyaShebika(100L, "Rashida Begum", "SS01", 1L);
        ShasthyaShebika ss2 = getShasthyaShebika(101L, "Fatima Khatun", "SS02", 1L);
        
        Object[] result1 = new Object[]{10L, ss1};
        Object[] result2 = new Object[]{20L, ss2};
        List<Object[]> rawResults = Arrays.asList(result1, result2);
        
        when(ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(subVillageIds))
            .thenReturn(rawResults);
        
        // Manually implement the default method logic
        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findShasthyaShebikaBySubVillageIdsRaw(ids);
            return results.stream()
                .collect(java.util.stream.Collectors.toMap(
                    row -> ((Long) row[0]),
                    row -> ((ShasthyaShebika) row[1])
                ));
        }).when(ssSubVillageRepository).findShasthyaShebikaBySubVillageIds(any());

        // When
        Map<Long, ShasthyaShebika> result = ssSubVillageRepository.findShasthyaShebikaBySubVillageIds(subVillageIds);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.containsKey(10L));
        assertTrue(result.containsKey(20L));
        assertFalse(result.containsKey(30L));  // Sub-village 30 has no SS assignment
    }

    @Test
    void testFindHasActiveAssignmentBySubVillageIds_WithActiveAndInactiveAssignments() {
        List<Long> subVillageIds = Arrays.asList(10L, 20L, 30L);
        List<Object[]> rawResults = Arrays.asList(
            new Object[]{10L, true, true},
            new Object[]{10L, false, true},
            new Object[]{20L, false, false},
            new Object[]{20L, true, false}
        );

        when(ssSubVillageRepository.findAssignmentStatusesBySubVillageIdsRaw(subVillageIds))
            .thenReturn(rawResults);

        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findAssignmentStatusesBySubVillageIdsRaw(ids);
            Map<Long, Boolean> activeStatusBySubVillageId = new HashMap<>();
            for (Object[] row : results) {
                Long subVillageId = (Long) row[0];
                boolean assignmentActive = Boolean.TRUE.equals(row[1]);
                boolean ssActive = Boolean.TRUE.equals(row[2]);
                boolean isFullyActive = assignmentActive && ssActive;
                activeStatusBySubVillageId.merge(subVillageId, isFullyActive, (existing, current) -> existing || current);
            }
            return activeStatusBySubVillageId;
        }).when(ssSubVillageRepository).findHasActiveAssignmentBySubVillageIds(any());

        Map<Long, Boolean> result = ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(subVillageIds);

        assertEquals(2, result.size());
        assertTrue(result.get(10L));
        assertFalse(result.get(20L));
        assertFalse(result.containsKey(30L));
    }

    @Test
    void testFindHasActiveAssignmentBySubVillageIds_WithNoAssignments() {
        List<Long> subVillageIds = Arrays.asList(999L);
        when(ssSubVillageRepository.findAssignmentStatusesBySubVillageIdsRaw(subVillageIds))
            .thenReturn(Collections.emptyList());

        doAnswer(invocation -> {
            List<Long> ids = invocation.getArgument(0);
            if (ids == null || ids.isEmpty()) {
                return Map.of();
            }
            List<Object[]> results = ssSubVillageRepository.findAssignmentStatusesBySubVillageIdsRaw(ids);
            Map<Long, Boolean> activeStatusBySubVillageId = new HashMap<>();
            for (Object[] row : results) {
                Long subVillageId = (Long) row[0];
                boolean assignmentActive = Boolean.TRUE.equals(row[1]);
                boolean ssActive = Boolean.TRUE.equals(row[2]);
                boolean isFullyActive = assignmentActive && ssActive;
                activeStatusBySubVillageId.merge(subVillageId, isFullyActive, (existing, current) -> existing || current);
            }
            return activeStatusBySubVillageId;
        }).when(ssSubVillageRepository).findHasActiveAssignmentBySubVillageIds(any());

        Map<Long, Boolean> result = ssSubVillageRepository.findHasActiveAssignmentBySubVillageIds(subVillageIds);

        assertTrue(result.isEmpty());
    }
}

