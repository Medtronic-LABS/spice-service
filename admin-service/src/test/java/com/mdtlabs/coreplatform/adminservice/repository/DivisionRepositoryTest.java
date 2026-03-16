package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;

/**
 * Unit tests for DivisionRepository (Phase 2: Division entity and region upload design).
 * Verifies the repository interface declares the required methods for region upload and metadata.
 */
class DivisionRepositoryTest {

    @Test
    void divisionRepositoryExtendsJpaRepository() {
        assertTrue(java.util.Arrays.asList(DivisionRepository.class.getInterfaces())
                .contains(org.springframework.data.jpa.repository.JpaRepository.class));
    }

    @Test
    void hasFindByCountryIdAndIsDeletedFalseAndIsActiveTrue() throws Exception {
        Method m = DivisionRepository.class.getMethod(
                "findByCountryIdAndIsDeletedFalseAndIsActiveTrue", Long.class);
        assertNotNull(m);
        assertTrue(java.util.List.class.isAssignableFrom(m.getReturnType()));
    }

    @Test
    void hasFindByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue() throws Exception {
        Method m = DivisionRepository.class.getMethod(
                "findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue", Long.class, String.class);
        assertNotNull(m);
        assertTrue(Division.class.isAssignableFrom(m.getReturnType()) || m.getReturnType() == Division.class);
    }
}
