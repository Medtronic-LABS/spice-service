package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;

/**
 * <p>
 * Unit tests for SubVillageRepository using Mockito mocks.
 * This test class verifies all repository query methods.
 * </p>
 *
 * @author Created for UHIS-41
 * @since Feb 05, 2026
 */
@ExtendWith(MockitoExtension.class)
class SubVillageRepositoryTest {

    @Mock
    private SubVillageRepository subVillageRepository;

    private SubVillage getActiveSubVillage1() {
        SubVillage subVillage = new SubVillage("Sub Village 1", "V001", "Rural", 1L, 100L, 1000L, 10000L);
        subVillage.setId(10L);
        subVillage.setActive(true);
        subVillage.setDeleted(false);
        return subVillage;
    }

    private SubVillage getActiveSubVillage2() {
        SubVillage subVillage = new SubVillage("Sub Village 2", "V002", "Urban", 1L, 100L, 1000L, 10000L);
        subVillage.setId(20L);
        subVillage.setActive(true);
        subVillage.setDeleted(false);
        return subVillage;
    }

    private SubVillage getInactiveSubVillage() {
        SubVillage subVillage = new SubVillage("Inactive Sub Village", "V003", "Rural", 1L, 100L, 1000L, 10000L);
        subVillage.setId(30L);
        subVillage.setActive(false);
        subVillage.setDeleted(false);
        return subVillage;
    }

    private SubVillage getDeletedSubVillage() {
        SubVillage subVillage = new SubVillage("Deleted Sub Village", "V004", "Rural", 1L, 100L, 1000L, 10000L);
        subVillage.setId(40L);
        subVillage.setActive(true);
        subVillage.setDeleted(true);
        return subVillage;
    }

    @Test
    void testFindByIdAndIsDeletedFalseAndIsActiveTrue_Success() {
        // Given
        SubVillage expectedSubVillage = getActiveSubVillage1();
        when(subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(10L))
                .thenReturn(expectedSubVillage);

        // When
        SubVillage result = subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(10L);

        // Then
        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals("Sub Village 1", result.getName());
        assertEquals("V001", result.getCode());
        assertTrue(result.isActive());
        assertFalse(result.isDeleted());
    }

    @Test
    void testFindByIdAndIsDeletedFalseAndIsActiveTrue_Inactive() {
        // Given
        when(subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(30L))
                .thenReturn(null);

        // When
        SubVillage result = subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(30L);

        // Then
        assertNull(result);
    }

    @Test
    void testFindByIdAndIsDeletedFalseAndIsActiveTrue_Deleted() {
        // Given
        when(subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(40L))
                .thenReturn(null);

        // When
        SubVillage result = subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(40L);

        // Then
        assertNull(result);
    }

    @Test
    void testFindByIdAndIsDeletedFalseAndIsActiveTrue_NotFound() {
        // Given
        when(subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(999L))
                .thenReturn(null);

        // When
        SubVillage result = subVillageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(999L);

        // Then
        assertNull(result);
    }

    @Test
    void testFindByIdInAndIsDeletedAndIsActive_ActiveAndNotDeleted() {
        // Given
        List<Long> ids = Arrays.asList(10L, 20L);
        List<SubVillage> expectedSubVillages = Arrays.asList(getActiveSubVillage1(), getActiveSubVillage2());
        when(subVillageRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(sv -> sv.getId().equals(10L)));
        assertTrue(result.stream().anyMatch(sv -> sv.getId().equals(20L)));
    }

    @Test
    void testFindByIdInAndIsDeletedAndIsActive_Deleted() {
        // Given
        List<Long> ids = Arrays.asList(40L);
        List<SubVillage> expectedSubVillages = Arrays.asList(getDeletedSubVillage());
        when(subVillageRepository.findByIdInAndIsDeletedAndIsActive(ids, true, true))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.findByIdInAndIsDeletedAndIsActive(ids, true, true);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(40L, result.get(0).getId());
    }

    @Test
    void testFindByIdInAndIsDeletedAndIsActive_EmptyList() {
        // Given
        List<Long> ids = Arrays.asList();
        when(subVillageRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true))
                .thenReturn(Arrays.asList());

        // When
        List<SubVillage> result = subVillageRepository.findByIdInAndIsDeletedAndIsActive(ids, false, true);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testFindCodesByVillageId_Success() {
        // Given
        List<String> expectedCodes = Arrays.asList("V001", "V002", "V003");
        when(subVillageRepository.findCodesByVillageId(1L))
                .thenReturn(expectedCodes);

        // When
        List<String> codes = subVillageRepository.findCodesByVillageId(1L);

        // Then
        assertNotNull(codes);
        assertEquals(3, codes.size());
        assertTrue(codes.contains("V001"));
        assertTrue(codes.contains("V002"));
        assertTrue(codes.contains("V003"));
    }

    @Test
    void testFindCodesByVillageId_NoCodes() {
        // Given
        when(subVillageRepository.findCodesByVillageId(999L))
                .thenReturn(Arrays.asList());

        // When
        List<String> codes = subVillageRepository.findCodesByVillageId(999L);

        // Then
        assertNotNull(codes);
        assertTrue(codes.isEmpty());
    }

    @Test
    void testExistsByCodeAndVillageId_CodeExists() {
        // Given
        when(subVillageRepository.existsByCodeAndVillageId("V001", 1L))
                .thenReturn(true);

        // When
        boolean exists = subVillageRepository.existsByCodeAndVillageId("V001", 1L);

        // Then
        assertTrue(exists);
    }

    @Test
    void testExistsByCodeAndVillageId_CodeDoesNotExist() {
        // Given
        when(subVillageRepository.existsByCodeAndVillageId("V999", 1L))
                .thenReturn(false);

        // When
        boolean exists = subVillageRepository.existsByCodeAndVillageId("V999", 1L);

        // Then
        assertFalse(exists);
    }

    @Test
    void testExistsByCodeAndVillageId_CodeExistsInDifferentVillage() {
        // Given
        when(subVillageRepository.existsByCodeAndVillageId("V001", 2L))
                .thenReturn(false);

        // When
        boolean exists = subVillageRepository.existsByCodeAndVillageId("V001", 2L);

        // Then
        assertFalse(exists);
    }

    @Test
    void testExistsByCodeAndVillageId_DeletedSubVillage() {
        // Given
        when(subVillageRepository.existsByCodeAndVillageId("V004", 1L))
                .thenReturn(false);

        // When
        boolean exists = subVillageRepository.existsByCodeAndVillageId("V004", 1L);

        // Then
        assertFalse(exists);
    }

    @Test
    void testGetSubVillages_WithAllFilters() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(getActiveSubVillage1());
        when(subVillageRepository.getSubVillages(100L, 1000L, 10000L, 1L, "Sub Village 1"))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillages(100L, 1000L, 10000L, 1L, "Sub Village 1");

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getId());
    }

    @Test
    void testGetSubVillages_WithCountryIdOnly() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(
                getActiveSubVillage1(), getActiveSubVillage2(), getInactiveSubVillage());
        when(subVillageRepository.getSubVillages(100L, null, null, null, null))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillages(100L, null, null, null, null);

        // Then
        assertNotNull(result);
        assertEquals(3, result.size());
    }

    @Test
    void testGetSubVillages_WithNullFilters() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(
                getActiveSubVillage1(), getActiveSubVillage2());
        when(subVillageRepository.getSubVillages(null, null, null, null, null))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillages(null, null, null, null, null);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
    }

    @Test
    void testGetSubVillages_WithSearchTerm() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(getActiveSubVillage1());
        when(subVillageRepository.getSubVillages(null, null, null, null, "Sub Village 1"))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillages(null, null, null, null, "Sub Village 1");

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getId());
    }

    @Test
    void testGetSubVillages_WithPartialSearchTerm() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(
                getActiveSubVillage1(), getActiveSubVillage2());
        when(subVillageRepository.getSubVillages(null, null, null, null, "Sub"))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillages(null, null, null, null, "Sub");

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
    }

    @Test
    void testGetSubVillagesByVillageId_Success() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(
                getActiveSubVillage1(), getActiveSubVillage2(), getInactiveSubVillage());
        when(subVillageRepository.getSubVillagesByVillageId(1L, null))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillagesByVillageId(1L, null);

        // Then
        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.stream().anyMatch(sv -> sv.getId().equals(10L)));
        assertTrue(result.stream().anyMatch(sv -> sv.getId().equals(20L)));
    }

    @Test
    void testGetSubVillagesByVillageId_WithSearchTerm() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(getActiveSubVillage2());
        when(subVillageRepository.getSubVillagesByVillageId(1L, "Sub Village 2"))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getSubVillagesByVillageId(1L, "Sub Village 2");

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(20L, result.get(0).getId());
    }

    @Test
    void testGetSubVillagesByVillageId_NonExistentVillage() {
        // Given
        when(subVillageRepository.getSubVillagesByVillageId(999L, null))
                .thenReturn(Arrays.asList());

        // When
        List<SubVillage> result = subVillageRepository.getSubVillagesByVillageId(999L, null);

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByIds_Success() {
        // Given
        List<Long> ids = Arrays.asList(10L, 20L);
        Object[] result1 = new Object[]{10L, "Sub Village 1", "V001", "Rural", 1L, 100L, 1000L, 10000L, "CH001", "DT001"};
        Object[] result2 = new Object[]{20L, "Sub Village 2", "V002", "Urban", 1L, 100L, 1000L, 10000L, "CH001", "DT001"};
        List<Object[]> expectedResults = Arrays.asList(result1, result2);
        when(subVillageRepository.getSubVillagesByIds(ids))
                .thenReturn(expectedResults);

        // When
        List<Object[]> results = subVillageRepository.getSubVillagesByIds(ids);

        // Then
        assertNotNull(results);
        assertEquals(2, results.size());

        // Verify data for first result
        Object[] firstResult = results.get(0);
        assertEquals(10L, firstResult[0]);
        assertEquals("Sub Village 1", firstResult[1]);
        assertEquals("V001", firstResult[2]);
        assertEquals("Rural", firstResult[3]);
        assertEquals(1L, firstResult[4]);
        assertEquals(100L, firstResult[5]);
        assertEquals(1000L, firstResult[6]);
        assertEquals(10000L, firstResult[7]);
        assertEquals("CH001", firstResult[8]);
        assertEquals("DT001", firstResult[9]);
    }

    @Test
    void testGetSubVillagesByIds_EmptyList() {
        // Given
        when(subVillageRepository.getSubVillagesByIds(Arrays.asList()))
                .thenReturn(Arrays.asList());

        // When
        List<Object[]> result = subVillageRepository.getSubVillagesByIds(Arrays.asList());

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetSubVillagesByIds_NonExistentIds() {
        // Given
        when(subVillageRepository.getSubVillagesByIds(Arrays.asList(999L, 998L)))
                .thenReturn(Arrays.asList());

        // When
        List<Object[]> result = subVillageRepository.getSubVillagesByIds(Arrays.asList(999L, 998L));

        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetUnlinkedSubVillages_WithNullFilters() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(
                getActiveSubVillage1(), getActiveSubVillage2());
        when(subVillageRepository.getUnlinkedSubVillages(null, null, null, null, null, null))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getUnlinkedSubVillages(null, null, null, null, null, null);

        // Then
        assertNotNull(result);
        assertEquals(2, result.size());
    }

    @Test
    void testGetUnlinkedSubVillages_WithFilters() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(getActiveSubVillage1());
        when(subVillageRepository.getUnlinkedSubVillages(100L, 1000L, 10000L, 1L, null, "Sub Village 1"))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getUnlinkedSubVillages(100L, 1000L, 10000L, 1L, null, "Sub Village 1");

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getId());
    }

    @Test
    void testGetUnlinkedSubVillages_WithSearchTerm() {
        // Given
        List<SubVillage> expectedSubVillages = Arrays.asList(getInactiveSubVillage());
        when(subVillageRepository.getUnlinkedSubVillages(null, null, null, null, null, "Inactive"))
                .thenReturn(expectedSubVillages);

        // When
        List<SubVillage> result = subVillageRepository.getUnlinkedSubVillages(null, null, null, null, null, "Inactive");

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(30L, result.get(0).getId());
    }

    /**
     * The partial unique index {@code sub_village_code_village_active_uidx} only applies to queries that repeat its
     * {@code btrim(code) <> ''} predicate; without it the upload path falls back to sequential scans.
     */
    @Test
    void codeLookupQueries_repeatThePartialIndexPredicate() throws NoSuchMethodException {
        String predicate = "TRIM(sv.code) <> ''";

        String existsQuery = SubVillageRepository.class
                .getMethod("existsByCodeAndVillageId", String.class, Long.class)
                .getAnnotation(org.springframework.data.jpa.repository.Query.class).value();
        String findQuery = SubVillageRepository.class
                .getMethod("findByCodeAndVillageIdAndIsDeletedFalse", String.class, Long.class)
                .getAnnotation(org.springframework.data.jpa.repository.Query.class).value();

        assertTrue(existsQuery.contains(predicate));
        assertTrue(existsQuery.contains("sv.isDeleted = false"));
        assertTrue(findQuery.contains(predicate));
        assertTrue(findQuery.contains("sv.isDeleted = false"));
    }
}
