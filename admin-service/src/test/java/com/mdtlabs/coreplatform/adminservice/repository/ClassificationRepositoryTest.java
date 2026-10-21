package com.mdtlabs.coreplatform.adminservice.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.EntityGraph;

class ClassificationRepositoryTest {

    @Test
    void classificationsLoadBrandsAndCountry() throws Exception {
        EntityGraph graph = ClassificationRepository.class.getMethod("getClassifications", Long.class)
                .getAnnotation(EntityGraph.class);
        assertEquals(List.of("brands", "country"), List.of(graph.attributePaths()));
    }
}
