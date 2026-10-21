package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

/** Metadata of the repository methods added for the open-in-view disablement (executed in the *IT tests). */
class HealthFacilityRepositoryTest {

    @Test
    void linkedVillageIdProjectionsSelectOnlyIds() throws Exception {
        Query byId = HealthFacilityRepository.class.getMethod("findLinkedVillageIdsByHealthFacilityId", Long.class)
                .getAnnotation(Query.class);
        Query byTenants = HealthFacilityRepository.class.getMethod("findLinkedVillageIdsByTenantIds", List.class)
                .getAnnotation(Query.class);
        assertNotNull(byId);
        assertNotNull(byTenants);
        assertTrue(byId.value().startsWith("SELECT village.id FROM HealthFacility"));
        assertTrue(byTenants.value().startsWith("SELECT village.id FROM HealthFacility"));
    }

    @Test
    void fhirIdFinderLoadsCultureWithALoadGraphSoEagerAssociationsStayEager() throws Exception {
        EntityGraph graph = HealthFacilityRepository.class
                .getMethod("findByFhirIdAndIsDeletedFalseAndIsActiveTrue", String.class)
                .getAnnotation(EntityGraph.class);
        assertEquals(List.of("culture"), List.of(graph.attributePaths()));
        assertEquals(EntityGraph.EntityGraphType.LOAD, graph.type());
    }
}
