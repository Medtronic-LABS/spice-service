package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;

class MedicationRepositoryTest {

    @Test
    void graphFindersLoadGroupsOnly() throws Exception {
        EntityGraph byId = MedicationRepository.class
                .getMethod("findWithGroupsByIdAndIsDeletedFalseAndIsActiveTrue", Long.class)
                .getAnnotation(EntityGraph.class);
        EntityGraph byName = MedicationRepository.class
                .getMethod("findWithGroupsByNameAndIsDeletedFalseAndIsActiveTrue", String.class)
                .getAnnotation(EntityGraph.class);
        assertEquals(List.of("groups"), List.of(byId.attributePaths()));
        assertEquals(List.of("groups"), List.of(byName.attributePaths()));
    }

    @Test
    void existingFindersAreUnchanged() throws Exception {
        assertNull(MedicationRepository.class.getMethod("findByIdAndIsDeletedFalseAndIsActiveTrue", Long.class)
                .getAnnotation(EntityGraph.class));
    }

    @Test
    void pagedListDoesNotJoinTheMandatoryCategory() throws Exception {
        assertNull(MedicationRepository.class.getMethod("getAllMedications", String.class, Long.class,
                Pageable.class, List.class, List.class, List.class).getAnnotation(EntityGraph.class));
    }
}
